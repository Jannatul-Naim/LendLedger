"""
Request and response models (pydantic).

Only the Java backend calls this service. Field names are camelCase so they match
the Java records exactly (no name mapping needed on either side).
Money travels as Decimal (never float) so no cents get lost.
"""
from datetime import date
from decimal import Decimal
from typing import Literal, Optional

from pydantic import BaseModel, Field


# ---------------------------------------------------------------- settle-up

class Member(BaseModel):
    userId: int
    name: str


class ExpenseShare(BaseModel):
    userId: int
    amount: Decimal = Field(ge=0)


class Expense(BaseModel):
    id: int
    paidByUserId: int
    amount: Decimal = Field(gt=0)
    shares: list[ExpenseShare] = Field(min_length=1)


class Settlement(BaseModel):
    fromUserId: int  # the person who paid back
    toUserId: int    # the person who received the money
    amount: Decimal = Field(gt=0)


class SettleUpRequest(BaseModel):
    members: list[Member] = Field(min_length=1)
    expenses: list[Expense] = []
    settlements: list[Settlement] = []


class MemberBalance(BaseModel):
    userId: int
    name: str
    paid: Decimal                 # expenses this member paid for the group
    share: Decimal                # this member's part of all expenses
    settlementsSent: Decimal      # money this member paid back to others
    settlementsReceived: Decimal  # money this member received from others
    net: Decimal                  # > 0: the group owes them, < 0: they owe the group


class Transfer(BaseModel):
    fromUserId: int
    fromName: str
    toUserId: int
    toName: str
    amount: Decimal


class SettleUpResponse(BaseModel):
    totalExpenses: Decimal
    balances: list[MemberBalance]
    transfers: list[Transfer]


# ---------------------------------------------------------------- dashboard statistics

class RecordRow(BaseModel):
    """One lend/borrow record, already seen from the user's side (direction flipped for shared ones)."""
    id: int
    type: Literal["MONEY", "ITEM"]
    direction: Literal["LEND", "BORROW"]
    status: str
    personName: str
    transactionDate: date
    dueDate: Optional[date] = None
    amount: Optional[Decimal] = None           # money records only
    remainingAmount: Optional[Decimal] = None  # money records only
    displayValue: str = ""
    shared: bool = False


class DashboardRequest(BaseModel):
    today: date
    months: int = Field(default=6, ge=1, le=24)
    dueSoonDays: int = Field(default=7, ge=1, le=60)
    records: list[RecordRow] = []


class Totals(BaseModel):
    owedToMe: float
    iOwe: float
    net: float
    overdueAmount: float
    overdueCount: int
    openRecords: int
    itemsLentOut: int
    itemsBorrowed: int
    settledRecords: int
    pendingRecords: int


class MonthPoint(BaseModel):
    month: str   # "2026-07"
    label: str   # "Jul 2026"
    lent: float
    borrowed: float


class PersonBalance(BaseModel):
    name: str
    owedToMe: float
    iOwe: float
    net: float


class DueSoonRecord(BaseModel):
    id: int
    personName: str
    type: str
    direction: str
    displayValue: str
    dueDate: date
    daysLeft: int


class DashboardResponse(BaseModel):
    totals: Totals
    monthly: list[MonthPoint]
    statusCounts: dict[str, int]
    typeCounts: dict[str, int]
    topPeople: list[PersonBalance]
    dueSoon: list[DueSoonRecord]
