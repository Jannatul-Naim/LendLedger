# lendledger-fastapi

A small Python service used **only** by the LendLedger Spring Boot backend for two calculations:

| Endpoint | What it does |
|---|---|
| `GET /health` | `{"status": "ok"}` – no key needed |
| `POST /settle-up` | group members, expenses and payments → each member's balance + a short list of "who pays whom" |
| `POST /stats/dashboard` | one user's records → totals, monthly sums, counts by status/type, top people, due soon |

The browser never calls this service. The backend sends the header `X-Internal-Key`; its value must
equal the environment variable `LENDLEDGER_INTERNAL_KEY` (default `lendledger-internal-key-change-me`,
the same default as `app.fastapi.api-key` in the backend). Wrong or missing key → 401.

## Files
| File | Purpose |
|---|---|
| `app/main.py` | FastAPI app and the three routes |
| `app/models.py` | Pydantic request/response models (money is `Decimal`, sent as strings) |
| `app/settle_up.py` | balances with a pandas table + greedy matching of debtors to creditors |
| `app/stats.py` | dashboard numbers with pandas (group by month, status, type, person) |
| `app/security.py` | checks the `X-Internal-Key` header |
| `tests/` | pytest tests for both calculations and the key check |

## Run
```bash
python -m venv .venv
source .venv/bin/activate        # Windows: .venv\Scripts\activate
pip install -r requirements.txt
uvicorn app.main:app --port 8000
```
Docs: http://localhost:8000/docs · Tests: `pytest`
