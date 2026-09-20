"""KOVIAN governance runtime primitives.

These primitives are intentionally datastore-neutral. Domain applications remain
the source of truth; this layer validates canonical identity and governed events.
"""
from __future__ import annotations
from dataclasses import dataclass
from datetime import datetime, timezone
import hashlib, hmac, json, re
from typing import Any, Mapping

_ID = re.compile(r"^[A-Za-z0-9][A-Za-z0-9._:-]{0,199}$")
_EVENT = re.compile(r"^[a-z0-9][a-z0-9_.:-]{0,127}$")

@dataclass(frozen=True)
class CanonicalSubject:
    subject_id: str
    tenant_id: str
    status: str = "active"
    source: str = "kovian"

    def validate(self) -> "CanonicalSubject":
        if not _ID.fullmatch(self.subject_id) or not _ID.fullmatch(self.tenant_id):
            raise ValueError("Invalid canonical identity.")
        if self.status not in {"active", "suspended", "deleted"}:
            raise ValueError("Invalid subject status.")
        return self

@dataclass(frozen=True)
class GovernedEvent:
    event_id: str
    event_type: str
    subject_id: str
    tenant_id: str
    source: str
    schema_version: str
    occurred_at: datetime
    purpose: str
    payload: Mapping[str, Any]

    def validate(self, now: datetime | None = None) -> "GovernedEvent":
        if not _ID.fullmatch(self.event_id) or not _ID.fullmatch(self.subject_id) or not _ID.fullmatch(self.tenant_id):
            raise ValueError("Invalid event identity.")
        if not _EVENT.fullmatch(self.event_type) or self.schema_version != "kovian.event.v1":
            raise ValueError("Invalid governed event schema.")
        current = now or datetime.now(timezone.utc)
        if self.occurred_at.tzinfo is None or self.occurred_at > current:
            raise ValueError("Event timestamp cannot be in the future.")
        if not self.source or not self.purpose:
            raise ValueError("Event source and purpose are required.")
        return self

def sign_subject(subject: CanonicalSubject, secret: bytes) -> str:
    subject.validate()
    if len(secret) < 32:
        raise ValueError("Identity signing secret must contain at least 32 bytes.")
    payload = json.dumps({"subject_id":subject.subject_id,"tenant_id":subject.tenant_id,"status":subject.status,"source":subject.source},sort_keys=True,separators=(",",":")).encode()
    return hmac.new(secret,payload,hashlib.sha256).hexdigest()

def verify_subject(subject: CanonicalSubject, signature: str, secret: bytes) -> bool:
    if not re.fullmatch(r"[0-9a-f]{64}", signature):
        return False
    return hmac.compare_digest(sign_subject(subject,secret),signature)
