"""Small, dependency-free governance primitives used by platform contract tests."""
from __future__ import annotations

from dataclasses import dataclass
from datetime import datetime, timezone
import hashlib
import hmac
import json
from typing import Any, Mapping


@dataclass(frozen=True)
class CanonicalSubject:
    subject_id: str
    tenant_id: str

    def canonical_bytes(self) -> bytes:
        if not self.subject_id.strip() or not self.tenant_id.strip():
            raise ValueError("subject_id and tenant_id are required")
        return json.dumps(
            {"subject_id": self.subject_id, "tenant_id": self.tenant_id},
            sort_keys=True,
            separators=(",", ":"),
        ).encode("utf-8")


def sign_subject(subject: CanonicalSubject, secret: bytes) -> str:
    if len(secret) < 32:
        raise ValueError("signing secret must be at least 32 bytes")
    return hmac.new(secret, subject.canonical_bytes(), hashlib.sha256).hexdigest()


def verify_subject(subject: CanonicalSubject, signature: str, secret: bytes) -> bool:
    if not isinstance(signature, str) or len(signature) != 64 or len(secret) < 32:
        return False
    return hmac.compare_digest(sign_subject(subject, secret), signature)


@dataclass(frozen=True)
class GovernedEvent:
    event_id: str
    event_type: str
    subject_id: str
    tenant_id: str
    domain: str
    schema_version: str
    occurred_at: datetime
    source: str
    payload: Mapping[str, Any]

    def validate(self) -> "GovernedEvent":
        required = {
            "event_id": self.event_id,
            "event_type": self.event_type,
            "subject_id": self.subject_id,
            "tenant_id": self.tenant_id,
            "domain": self.domain,
            "schema_version": self.schema_version,
            "source": self.source,
        }
        if any(not isinstance(value, str) or not value.strip() for value in required.values()):
            raise ValueError("event identity fields must be non-empty strings")
        if self.schema_version != "kovian.event.v1":
            raise ValueError("unsupported event schema version")
        if self.occurred_at.tzinfo is None or self.occurred_at.utcoffset() is None:
            raise ValueError("occurred_at must be timezone-aware")
        if self.occurred_at.astimezone(timezone.utc) > datetime.now(timezone.utc):
            raise ValueError("occurred_at cannot be in the future")
        if not isinstance(self.payload, Mapping):
            raise ValueError("payload must be a mapping")
        return self
