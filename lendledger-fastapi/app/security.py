"""
Only the Java backend may call this service. It sends a shared secret in the
X-Internal-Key header (the same value as app.fastapi.api-key in application.properties).
"""
import os
import secrets

from fastapi import Header, HTTPException, status

INTERNAL_KEY = os.getenv("LENDLEDGER_INTERNAL_KEY", "lendledger-internal-key-change-me")


def require_internal_key(x_internal_key: str | None = Header(default=None)) -> None:
    if x_internal_key is None or not secrets.compare_digest(x_internal_key, INTERNAL_KEY):
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Missing or wrong X-Internal-Key")
