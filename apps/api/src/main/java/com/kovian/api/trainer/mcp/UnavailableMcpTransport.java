package com.kovian.api.trainer.mcp;

import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Default transport implementation reflecting the actual state discovered during audit:
 * The remote MCP server at https://mcp.mfitpersonal.com.br/mcp is identified,
 * but independent client authentication and transport authorization have not been
 * provisioned by MFIT Personal for external server-to-server consumption.
 */
@Component
public class UnavailableMcpTransport implements MfitMcpTransport {

    public static final String STATUS_UNAVAILABLE = "UNAVAILABLE_PENDING_AUTHORIZATION";

    @Override
    public McpResponse execute(McpRequest request) {
        return new McpResponse(
            STATUS_UNAVAILABLE,
            false,
            Map.of(
                "endpoint", MfitMcpContractRegistry.SERVER_ENDPOINT,
                "operation", request.operation().fullKey(),
                "reason", "Independent client transport is unprovisioned by MFIT Personal."
            ),
            "Operação não pôde ser enviada externamente: servidor MCP identificado, porém transporte e credenciais oficiais de produção aguardam autorização independente.",
            0
        );
    }

    @Override
    public String transportStatus() {
        return STATUS_UNAVAILABLE;
    }
}
