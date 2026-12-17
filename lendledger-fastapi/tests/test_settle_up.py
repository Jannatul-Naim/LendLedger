"""Tests for POST /settle-up (run: pytest)."""
from decimal import Decimal

from fastapi.testclient import TestClient

from app.main import app
from app.security import INTERNAL_KEY

client = TestClient(app)
HEADERS = {"X-Internal-Key": INTERNAL_KEY}

MEMBERS = [{"userId": 2, "name": "Rahim"}, {"userId": 3, "name": "Karim"}, {"userId": 5, "name": "Tanvir"}]

# The "Cox's Bazar Trip" group from sample-data.sql
TRIP = {
    "members": MEMBERS,
    "expenses": [
        {"id": 1, "paidByUserId": 2, "amount": "9000.00",
         "shares": [{"userId": 2, "amount": "3000"}, {"userId": 3, "amount": "3000"}, {"userId": 5, "amount": "3000"}]},
        {"id": 2, "paidByUserId": 3, "amount": "2400.00",
         "shares": [{"userId": 2, "amount": "1000"}, {"userId": 3, "amount": "600"}, {"userId": 5, "amount": "800"}]},
        {"id": 3, "paidByUserId": 5, "amount": "3000.00",
         "shares": [{"userId": 2, "amount": "1200"}, {"userId": 3, "amount": "900"}, {"userId": 5, "amount": "900"}]},
    ],
    "settlements": [{"fromUserId": 5, "toUserId": 2, "amount": "1000"}],
}


def post(body):
    return client.post("/settle-up", json=body, headers=HEADERS)


def test_trip_balances_and_transfers():
    res = post(TRIP)
    assert res.status_code == 200
    data = res.json()

    nets = {b["userId"]: b["net"] for b in data["balances"]}
    assert nets == {2: "2800.00", 3: "-2100.00", 5: "-700.00"}
    assert data["totalExpenses"] == "14400.00"

    transfers = {(t["fromUserId"], t["toUserId"]): t["amount"] for t in data["transfers"]}
    assert transfers == {(3, 2): "2100.00", (5, 2): "700.00"}


def test_balances_always_sum_to_zero_and_need_at_most_n_minus_1_payments():
    body = {
        "members": MEMBERS + [{"userId": 7, "name": "Sadia"}],
        "expenses": [
            {"id": 1, "paidByUserId": 2, "amount": "100.00",
             "shares": [{"userId": u, "amount": a} for u, a in [(2, "33.34"), (3, "33.33"), (5, "33.33")]]},
            {"id": 2, "paidByUserId": 7, "amount": "250.50",
             "shares": [{"userId": 3, "amount": "125.25"}, {"userId": 5, "amount": "125.25"}]},
        ],
    }
    data = post(body).json()
    assert sum(Decimal(b["net"]) for b in data["balances"]) == 0
    assert len(data["transfers"]) <= 3
    # everybody ends at zero after the suggested payments
    nets = {b["userId"]: Decimal(b["net"]) for b in data["balances"]}
    for t in data["transfers"]:
        nets[t["fromUserId"]] += Decimal(t["amount"])
        nets[t["toUserId"]] -= Decimal(t["amount"])
    assert all(v == 0 for v in nets.values())


def test_settled_group_needs_no_transfers():
    body = {
        "members": MEMBERS[:2],
        "expenses": [{"id": 1, "paidByUserId": 3, "amount": "500",
                      "shares": [{"userId": 2, "amount": "250"}, {"userId": 3, "amount": "250"}]}],
        "settlements": [{"fromUserId": 2, "toUserId": 3, "amount": "250"}],
    }
    data = post(body).json()
    assert data["transfers"] == []
    assert all(b["net"] == "0.00" for b in data["balances"])


def test_group_without_expenses():
    data = post({"members": MEMBERS}).json()
    assert data["transfers"] == [] and len(data["balances"]) == 3


def test_unknown_member_is_rejected():
    body = {"members": MEMBERS[:1], "expenses": TRIP["expenses"][:1]}
    assert post(body).status_code == 422


def test_shares_must_add_up():
    body = {"members": MEMBERS, "expenses": [
        {"id": 1, "paidByUserId": 2, "amount": "100", "shares": [{"userId": 2, "amount": "40"}]}]}
    res = post(body)
    assert res.status_code == 422
    assert "do not add up" in res.json()["detail"]


def test_key_is_required():
    assert client.post("/settle-up", json=TRIP).status_code == 401
    assert client.post("/settle-up", json=TRIP, headers={"X-Internal-Key": "wrong"}).status_code == 401
    assert client.get("/health").status_code == 200
