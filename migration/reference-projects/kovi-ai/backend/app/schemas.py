"""Validated API contracts for agent and tool orchestration."""
from pydantic import BaseModel, ConfigDict, Field, field_validator


class ConversationMessageCreate(BaseModel):
    model_config = ConfigDict(extra="forbid")

    conversation_id: str | None = Field(default=None, max_length=100)
    message: str = Field(min_length=1, max_length=20_000)

    @field_validator("message")
    @classmethod
    def message_must_not_be_blank(cls, value: str) -> str:
        if not value.strip():
            raise ValueError("Message must not be blank")
        return value


class ToolApprovalRequest(BaseModel):
    model_config = ConfigDict(extra="forbid")

    execution_id: str = Field(min_length=1, max_length=100)
    approved: bool
    reason: str | None = Field(default=None, max_length=1000)
