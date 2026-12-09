import type {KoviContext} from "../../core/types.js";
import type {KoviRiskLevel} from "../../core/contracts/kovi-platform.js";
import {AuthorizationError, ValidationError} from "../../core/errors.js";
import {IntegrationRegistry} from "./integration-registry.js";
import {ApprovalService} from "../approval/approval-service.js";
import {N8nIntegrationAdapter} from "./n8n-integration-adapter.js";import type {AuditService} from "../observability/audit-service.js";

export class IntegrationService {
  constructor(
    private readonly registry: IntegrationRegistry,
    private readonly approvals: ApprovalService,
    private readonly n8n: N8nIntegrationAdapter,
    private readonly audit?: AuditService
  ) {}

  list() { return this.registry.list(); }

  async execute(context: KoviContext, integrationId: string, operation: string, input: unknown, idempotencyKey?: string, approvalId?: string) {
    const integration = this.registry.get(integrationId);
    if (!integration || !integration.enabled) throw new ValidationError("Integration is unavailable.");
    if (integration.executor !== "n8n") throw new ValidationError("This integration is not configured for n8n execution.");
    if (!integration.operations.includes(operation)) throw new ValidationError("Integration operation is not allowlisted.");
    if (integration.requiresConfirmation && !approvalId) await this.approvals.request(context, integrationId + ":" + operation, input, integration.risk as KoviRiskLevel);
    if (approvalId) {
      await this.approvals.consumeApproved(context, approvalId, integrationId + ":" + operation);
    }
    try { const result=await this.n8n.execute(context, integrationId, operation, input, idempotencyKey); try{await this.audit?.log(context,{action:"execute",resourceType:"integration",resourceId:integrationId,success:true,metadata:{operation,executionId:result.executionId}});}catch{} return result; } catch(error) { try{await this.audit?.log(context,{action:"execute",resourceType:"integration",resourceId:integrationId,success:false,metadata:{operation,error:error instanceof Error?error.message:"unknown"}});}catch{} throw error; }
  }
}
