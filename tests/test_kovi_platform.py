from datetime import datetime, timezone, timedelta
import pytest
from runtime.kovi_platform import CanonicalSubject, GovernedEvent, sign_subject, verify_subject

def test_subject_is_signed_and_verified():
    s=CanonicalSubject("user:1","tenant:1")
    sig=sign_subject(s,b"x"*32)
    assert verify_subject(s,sig,b"x"*32)
    assert not verify_subject(CanonicalSubject("user:2","tenant:1"),sig,b"x"*32)

def test_event_rejects_future_timestamps():
    e=GovernedEvent("evt:1","fitness.workout.completed","user:1","tenant:1","fitness","kovian.event.v1",datetime.now(timezone.utc)+timedelta(minutes=1),"analytics",{})
    with pytest.raises(ValueError):
        e.validate()

def test_identity_requires_tenant_safe_identifiers():
    with pytest.raises(ValueError):
        CanonicalSubject("user/unsafe","tenant:1").validate()
