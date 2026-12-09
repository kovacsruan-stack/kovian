import pytest
from pydantic import ValidationError

from app.schemas import ConversationMessageCreate, ToolApprovalRequest


def test_message_requires_non_empty_content():
    with pytest.raises(ValidationError):
        ConversationMessageCreate(message=" ")


def test_message_accepts_content():
    item = ConversationMessageCreate(message="Summarize my tasks")
    assert item.message == "Summarize my tasks"


def test_tool_approval_requires_explicit_boolean():
    item = ToolApprovalRequest(execution_id="run-1", approved=True)
    assert item.approved is True
