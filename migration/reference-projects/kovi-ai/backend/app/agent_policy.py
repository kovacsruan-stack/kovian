"""Safety policy primitives for tool-using agents."""
from dataclasses import dataclass
from enum import StrEnum


class RiskLevel(StrEnum):
    READ_ONLY = "read_only"
    REVERSIBLE_WRITE = "reversible_write"
    SENSITIVE = "sensitive"
    DESTRUCTIVE = "destructive"


@dataclass(frozen=True, slots=True)
class ToolRequest:
    tool_name: str
    risk: RiskLevel
    requires_approval: bool = False


@dataclass(frozen=True, slots=True)
class ToolDecision:
    allowed: bool
    approval_required: bool
    reason: str


def evaluate_tool_request(request: ToolRequest, *, user_authorized: bool,
                          approval_granted: bool = False) -> ToolDecision:
    """Default-deny unauthorized actions; sensitive/destructive actions require approval."""
    if not request.tool_name.strip():
        return ToolDecision(False, False, "Tool name is required")
    if not user_authorized:
        return ToolDecision(False, False, "User has not authorized this tool")
    approval_needed = request.requires_approval or request.risk in {
        RiskLevel.SENSITIVE, RiskLevel.DESTRUCTIVE
    }
    if approval_needed and not approval_granted:
        return ToolDecision(False, True, "Explicit approval is required")
    return ToolDecision(True, False, "Authorized by policy")
