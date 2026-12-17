"""
LendLedger Python service (FastAPI).

    POST /settle-up        group balances + the fewest payments to settle everyone
    POST /stats/dashboard  statistics for the dashboard charts
    GET  /health           "is the service running?" (no key needed)

Start it (from the lendledger-fastapi folder):
    uvicorn app.main:app --port 8000
Interactive docs: http://localhost:8000/docs
"""
from fastapi import Depends, FastAPI, HTTPException

from .models import DashboardRequest, DashboardResponse, SettleUpRequest, SettleUpResponse
from .security import require_internal_key
from .settle_up import SettleUpError, settle_up
from .stats import dashboard

app = FastAPI(title="LendLedger statistics service", version="1.0.0")


@app.get("/health")
def health() -> dict:
    return {"status": "ok"}


@app.post("/settle-up", response_model=SettleUpResponse, dependencies=[Depends(require_internal_key)])
def settle_up_endpoint(request: SettleUpRequest) -> SettleUpResponse:
    try:
        return settle_up(request)
    except SettleUpError as e:
        raise HTTPException(status_code=422, detail=str(e)) from e


@app.post("/stats/dashboard", response_model=DashboardResponse, dependencies=[Depends(require_internal_key)])
def dashboard_endpoint(request: DashboardRequest) -> DashboardResponse:
    return dashboard(request)
