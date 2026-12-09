from app.agent_policy import RiskLevel, ToolRequest, evaluate_tool_request


def test_unauthorized_tool_is_denied():
    result = evaluate_tool_request(ToolRequest("read_data", RiskLevel.READ_ONLY), user_authorized=False)
    assert not result.allowed


def test_sensitive_tool_requires_approval():
    request = ToolRequest("send_message", RiskLevel.SENSITIVE)
    result = evaluate_tool_request(request, user_authorized=True)
    assert not result.allowed and result.approval_required


def test_sensitive_tool_runs_after_approval():
    result = evaluate_tool_request(ToolRequest("send_message", RiskLevel.SENSITIVE),
                                   user_authorized=True, approval_granted=True)
    assert result.allowed and not result.approval_required


def test_read_only_tool_can_run_when_authorized():
    result = evaluate_tool_request(ToolRequest("search", RiskLevel.READ_ONLY), user_authorized=True)
    assert result.allowed
