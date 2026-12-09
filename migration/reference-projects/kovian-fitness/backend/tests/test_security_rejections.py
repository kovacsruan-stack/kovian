from datetime import datetime, timedelta, timezone

import jwt
import pytest

from app.security import create_access_token, decode_access_token


def test_empty_subject_is_rejected(monkeypatch):
    monkeypatch.setenv("JWT_SECRET", "test-secret-that-is-at-least-32-characters-long")
    with pytest.raises(ValueError, match="subject"):
        create_access_token("   ")


def test_nonpositive_token_lifetime_is_rejected(monkeypatch):
    monkeypatch.setenv("JWT_SECRET", "test-secret-that-is-at-least-32-characters-long")
    with pytest.raises(ValueError, match="at least one minute"):
        create_access_token("user-1", expires_minutes=0)


def test_malformed_token_is_rejected(monkeypatch):
    monkeypatch.setenv("JWT_SECRET", "test-secret-that-is-at-least-32-characters-long")
    with pytest.raises(jwt.InvalidTokenError):
        decode_access_token("not.a.valid.jwt")


def test_access_token_rejects_a_different_secret(monkeypatch):
    monkeypatch.setenv("JWT_SECRET", "first-test-secret-that-is-at-least-32-characters")
    token = create_access_token("user-1")
    monkeypatch.setenv("JWT_SECRET", "second-test-secret-that-is-at-least-32-characters")
    with pytest.raises(jwt.InvalidTokenError):
        decode_access_token(token)


def test_short_jwt_secret_is_rejected(monkeypatch):
    monkeypatch.setenv("JWT_SECRET", "too-short")
    with pytest.raises(RuntimeError, match="at least 32 characters"):
        create_access_token("user-1")


@pytest.mark.parametrize("payload", [
    {"sub": "user-1"},
    {"type": "access"},
    {"sub": "", "type": "access"},
    {"sub": "   ", "type": "access"},
    {"sub": "user-1", "type": "refresh"},
])
def test_token_with_invalid_access_claims_is_rejected(monkeypatch, payload):
    secret = "test-secret-that-is-at-least-32-characters-long"
    monkeypatch.setenv("JWT_SECRET", secret)
    token = jwt.encode(payload, secret, algorithm="HS256")
    with pytest.raises(ValueError, match="Invalid access token"):
        decode_access_token(token)


def test_expired_access_token_is_rejected(monkeypatch):
    secret = "test-secret-that-is-at-least-32-characters-long"
    monkeypatch.setenv("JWT_SECRET", secret)
    token = jwt.encode(
        {
            "sub": "user-1",
            "type": "access",
            "iat": datetime.now(timezone.utc) - timedelta(minutes=2),
            "exp": datetime.now(timezone.utc) - timedelta(minutes=1),
        },
        secret,
        algorithm="HS256",
    )
    with pytest.raises(jwt.ExpiredSignatureError):
        decode_access_token(token)


def test_decode_rejects_missing_secret(monkeypatch):
    monkeypatch.delenv("JWT_SECRET", raising=False)
    with pytest.raises(RuntimeError, match="JWT_SECRET"):
        decode_access_token("not.a.valid.jwt")
