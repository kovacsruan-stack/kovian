import pytest
from pydantic import ValidationError

from app.schemas import ConversationMessageCreate, ToolApprovalRequest


def test_message_is_trimmed_only_for_validation_and_rejects_blank():
    with pytest.raises(ValidationError):
        ConversationMessageCreate(message="   ")


def test_message_rejects_unexpected_fields():
    with pytest.raises(ValidationError):
        ConversationMessageCreate(message="hello", is_admin=True)


def test_message_enforces_maximum_length():
    with pytest.raises(ValidationError):
        ConversationMessageCreate(message="x" * 20_001)


def test_tool_approval_requires_explicit_boolean():
    with pytest.raises(ValidationError):
        ToolApprovalRequest(execution_id="exec-1", approved="perhaps")


def test_tool_approval_rejects_extra_fields():
    with pytest.raises(ValidationError):
        ToolApprovalRequest(execution_id="exec-1", approved=True, bypass=True)
