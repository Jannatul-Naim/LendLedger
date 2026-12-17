"""
Dashboard statistics for one user, calculated with pandas.

The Java backend sends all records of the user (already seen from the user's side:
direction LEND = "I lent"). We answer with totals, a monthly series for the bar chart,
counts for the doughnut charts, the people with the biggest open balances and the
records that are due soon.
"""
from datetime import date

import pandas as pd

from .models import (DashboardRequest, DashboardResponse, DueSoonRecord, MonthPoint,
                     PersonBalance, RecordRow, Totals)

OPEN = ["ACTIVE", "PARTIALLY_PAID", "OVERDUE"]


def _money(value) -> float:
    return round(float(value), 2)


def dashboard(request: DashboardRequest) -> DashboardResponse:
    df = pd.DataFrame([r.model_dump() for r in request.records])
    if df.empty:
        df = pd.DataFrame(columns=list(RecordRow.model_fields))

    df["amount"] = pd.to_numeric(df["amount"], errors="coerce").fillna(0.0)
    df["remainingAmount"] = pd.to_numeric(df["remainingAmount"], errors="coerce").fillna(0.0)

    is_open = df["status"].isin(OPEN)
    is_money = df["type"] == "MONEY"
    is_item = df["type"] == "ITEM"
    lend = df["direction"] == "LEND"
    borrow = df["direction"] == "BORROW"
    overdue = df["status"] == "OVERDUE"

    open_money = df[is_open & is_money]
    owed_to_me = open_money.loc[open_money["direction"] == "LEND", "remainingAmount"].sum()
    i_owe = open_money.loc[open_money["direction"] == "BORROW", "remainingAmount"].sum()

    totals = Totals(
        owedToMe=_money(owed_to_me),
        iOwe=_money(i_owe),
        net=_money(owed_to_me - i_owe),
        overdueAmount=_money(df.loc[overdue & is_money, "remainingAmount"].sum()),
        overdueCount=int(overdue.sum()),
        openRecords=int(is_open.sum()),
        itemsLentOut=int((is_open & is_item & lend).sum()),
        itemsBorrowed=int((is_open & is_item & borrow).sum()),
        settledRecords=int((df["status"] == "SETTLED").sum()),
        pendingRecords=int((df["status"] == "PENDING_CONFIRMATION").sum()),
    )

    return DashboardResponse(
        totals=totals,
        monthly=_monthly(df[is_money & (df["status"] != "CANCELLED")], request.today, request.months),
        statusCounts={k: int(v) for k, v in df["status"].value_counts().sort_index().items()},
        typeCounts={k: int(v) for k, v in df["type"].value_counts().sort_index().items()},
        topPeople=_top_people(open_money),
        dueSoon=_due_soon(df[is_open], request.today, request.dueSoonDays),
    )


def _monthly(money: pd.DataFrame, today: date, months: int) -> list[MonthPoint]:
    """Money lent / borrowed per month for the last `months` months (empty months = 0)."""
    last = pd.Period(today, freq="M")
    periods = pd.period_range(end=last, periods=months, freq="M")

    if money.empty:
        table = pd.DataFrame(0.0, index=periods, columns=["LEND", "BORROW"])
    else:
        money = money.assign(month=pd.to_datetime(money["transactionDate"]).dt.to_period("M"))
        table = money.pivot_table(index="month", columns="direction", values="amount", aggfunc="sum", fill_value=0.0)
        table = table.reindex(index=periods, columns=["LEND", "BORROW"], fill_value=0.0).fillna(0.0)

    return [
        MonthPoint(month=str(p), label=p.strftime("%b %Y"), lent=_money(row["LEND"]), borrowed=_money(row["BORROW"]))
        for p, row in table.iterrows()
    ]


def _top_people(open_money: pd.DataFrame, limit: int = 5) -> list[PersonBalance]:
    """People with the biggest open money balance (in either direction)."""
    if open_money.empty:
        return []
    signed = open_money.assign(
        owedToMe=open_money["remainingAmount"].where(open_money["direction"] == "LEND", 0.0),
        iOwe=open_money["remainingAmount"].where(open_money["direction"] == "BORROW", 0.0),
    )
    people = signed.groupby("personName")[["owedToMe", "iOwe"]].sum()
    people["net"] = people["owedToMe"] - people["iOwe"]
    people = people.loc[people["net"].abs().sort_values(ascending=False).index].head(limit)
    return [
        PersonBalance(name=name, owedToMe=_money(r.owedToMe), iOwe=_money(r.iOwe), net=_money(r.net))
        for name, r in people.iterrows()
    ]


def _due_soon(open_records: pd.DataFrame, today: date, days: int) -> list[DueSoonRecord]:
    """Open records due between today and today + days, soonest first."""
    with_due = open_records.dropna(subset=["dueDate"])
    if with_due.empty:
        return []
    due = pd.to_datetime(with_due["dueDate"])
    days_left = (due - pd.Timestamp(today)).dt.days
    soon = with_due.assign(daysLeft=days_left)
    soon = soon[(soon["daysLeft"] >= 0) & (soon["daysLeft"] <= days)].sort_values(["daysLeft", "id"])
    return [
        DueSoonRecord(id=int(r.id), personName=r.personName, type=r.type, direction=r.direction,
                      displayValue=r.displayValue, dueDate=r.dueDate, daysLeft=int(r.daysLeft))
        for r in soon.itertuples()
    ]
