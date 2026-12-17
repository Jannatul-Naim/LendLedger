"""Tests for POST /stats/dashboard (run: pytest)."""
from fastapi.testclient import TestClient

from app.main import app
from app.security import INTERNAL_KEY

client = TestClient(app)
HEADERS = {"X-Internal-Key": INTERNAL_KEY}


def record(id, type="MONEY", direction="LEND", status="ACTIVE", person="Karim", date="2026-12-01",
           due=None, amount=None, remaining=None, shared=False):
    return {"id": id, "type": type, "direction": direction, "status": status, "personName": person,
            "transactionDate": date, "dueDate": due, "amount": amount, "remainingAmount": remaining,
            "displayValue": f"record {id}", "shared": shared}


RECORDS = [
    record(1, amount="5000", remaining="5000", person="Sadia", due="2026-12-20"),
    record(2, direction="BORROW", status="PARTIALLY_PAID", amount="1200", remaining="700", person="Tanvir",
           date="2026-11-05"),
    record(3, status="OVERDUE", amount="800", remaining="800", person="Sadia", date="2026-10-01", due="2026-11-01"),
    record(4, status="SETTLED", amount="1500", remaining="0", date="2026-09-15"),
    record(5, type="ITEM", person="Sadia", due="2026-12-18"),
    record(6, type="ITEM", direction="BORROW", status="PENDING_CONFIRMATION"),
    record(7, status="CANCELLED", amount="999", remaining="999", date="2026-12-02"),
]


def post(body):
    res = client.post("/stats/dashboard", json=body, headers=HEADERS)
    assert res.status_code == 200, res.text
    return res.json()


def test_totals():
    t = post({"today": "2026-12-17", "records": RECORDS})["totals"]
    assert t["owedToMe"] == 5800.0          # 5000 + 800 (cancelled and settled do not count)
    assert t["iOwe"] == 700.0
    assert t["net"] == 5100.0
    assert t["overdueAmount"] == 800.0 and t["overdueCount"] == 1
    assert t["itemsLentOut"] == 1 and t["itemsBorrowed"] == 0   # the borrowed item is still pending
    assert t["settledRecords"] == 1 and t["pendingRecords"] == 1
    assert t["openRecords"] == 4


def test_monthly_series_has_every_month():
    monthly = post({"today": "2026-12-17", "months": 6, "records": RECORDS})["monthly"]
    assert [m["month"] for m in monthly] == ["2026-07", "2026-08", "2026-09", "2026-10", "2026-11", "2026-12"]
    by_month = {m["month"]: m for m in monthly}
    assert by_month["2026-12"]["lent"] == 5000.0          # record 7 is cancelled
    assert by_month["2026-11"]["borrowed"] == 1200.0
    assert by_month["2026-07"] == {"month": "2026-07", "label": "Jul 2026", "lent": 0.0, "borrowed": 0.0}


def test_counts_people_and_due_soon():
    data = post({"today": "2026-12-17", "records": RECORDS})
    assert data["statusCounts"]["ACTIVE"] == 2
    assert data["typeCounts"] == {"ITEM": 2, "MONEY": 5}
    assert data["topPeople"][0] == {"name": "Sadia", "owedToMe": 5800.0, "iOwe": 0.0, "net": 5800.0}
    assert [d["id"] for d in data["dueSoon"]] == [5, 1]   # due in 1 and 3 days; overdue one is in the past
    assert data["dueSoon"][0]["daysLeft"] == 1


def test_empty_user():
    data = post({"today": "2026-12-17", "records": []})
    assert data["totals"]["owedToMe"] == 0.0
    assert len(data["monthly"]) == 6
    assert data["topPeople"] == [] and data["dueSoon"] == [] and data["statusCounts"] == {}
