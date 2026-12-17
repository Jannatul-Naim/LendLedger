"""
Group settle-up: who has to pay whom, with as few payments as possible.

1. Every expense and settlement becomes rows in a pandas DataFrame:
      payer        +paid       (they spent money for the group)
      each member  -share      (their part of the expense)
      settlement   sender +sent, receiver -received
2. pivot_table() sums the rows per member  ->  net balance per member.
3. Greedy matching: the biggest debtor pays the biggest creditor, repeat.
   With n members this needs at most n - 1 payments.

All maths is done in whole cents (int) so there are no floating point errors.
"""
from decimal import Decimal

import pandas as pd

from .models import MemberBalance, SettleUpRequest, SettleUpResponse, Transfer

KINDS = ["paid", "share", "sent", "received"]


class SettleUpError(ValueError):
    """The ledger is inconsistent (unknown member, shares do not add up, ...)."""


def to_cents(amount: Decimal) -> int:
    return int((amount * 100).to_integral_value())


def from_cents(cents: int) -> Decimal:
    return (Decimal(int(cents)) / 100).quantize(Decimal("0.01"))


def balance_table(request: SettleUpRequest) -> pd.DataFrame:
    """One row per member with the columns paid, share, sent, received, net (all in cents)."""
    member_ids = [m.userId for m in request.members]
    known = set(member_ids)
    rows: list[tuple[int, str, int]] = []

    for expense in request.expenses:
        if to_cents(sum((s.amount for s in expense.shares), Decimal(0))) != to_cents(expense.amount):
            raise SettleUpError(f"Shares of expense {expense.id} do not add up to its amount")
        rows.append((expense.paidByUserId, "paid", to_cents(expense.amount)))
        rows.extend((share.userId, "share", to_cents(share.amount)) for share in expense.shares)

    for settlement in request.settlements:
        rows.append((settlement.fromUserId, "sent", to_cents(settlement.amount)))
        rows.append((settlement.toUserId, "received", to_cents(settlement.amount)))

    unknown = {user_id for user_id, _, _ in rows} - known
    if unknown:
        raise SettleUpError(f"Users {sorted(unknown)} are not members of the group")

    ledger = pd.DataFrame(rows, columns=["user_id", "kind", "cents"])
    if ledger.empty:
        table = pd.DataFrame(0, index=member_ids, columns=KINDS)
    else:
        table = ledger.pivot_table(index="user_id", columns="kind", values="cents", aggfunc="sum", fill_value=0)
        table = table.reindex(index=member_ids, columns=KINDS, fill_value=0)

    table = table.astype("int64")
    table["net"] = table["paid"] - table["share"] + table["sent"] - table["received"]
    return table


def minimal_transfers(net_cents: dict[int, int]) -> list[tuple[int, int, int]]:
    """Greedy matching of debtors to creditors. Returns (from_user, to_user, cents)."""
    creditors = sorted(((uid, c) for uid, c in net_cents.items() if c > 0), key=lambda x: (-x[1], x[0]))
    debtors = sorted(((uid, -c) for uid, c in net_cents.items() if c < 0), key=lambda x: (-x[1], x[0]))
    creditors = [list(c) for c in creditors]
    debtors = [list(d) for d in debtors]

    transfers = []
    i = j = 0
    while i < len(debtors) and j < len(creditors):
        pay = min(debtors[i][1], creditors[j][1])
        transfers.append((debtors[i][0], creditors[j][0], pay))
        debtors[i][1] -= pay
        creditors[j][1] -= pay
        if debtors[i][1] == 0:
            i += 1
        if creditors[j][1] == 0:
            j += 1
    return transfers


def settle_up(request: SettleUpRequest) -> SettleUpResponse:
    table = balance_table(request)
    names = {m.userId: m.name for m in request.members}

    balances = [
        MemberBalance(
            userId=int(user_id),
            name=names[user_id],
            paid=from_cents(row.paid),
            share=from_cents(row.share),
            settlementsSent=from_cents(row.sent),
            settlementsReceived=from_cents(row.received),
            net=from_cents(row.net),
        )
        for user_id, row in table.iterrows()
    ]

    transfers = [
        Transfer(fromUserId=f, fromName=names[f], toUserId=t, toName=names[t], amount=from_cents(cents))
        for f, t, cents in minimal_transfers({int(k): int(v) for k, v in table["net"].items()})
    ]

    total = from_cents(int(table["paid"].sum()))
    return SettleUpResponse(totalExpenses=total, balances=balances, transfers=transfers)
