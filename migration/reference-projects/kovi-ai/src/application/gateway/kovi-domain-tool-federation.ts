import type { KoviContext, ToolDefinition } from "../../core/types.js";
import type { KoviDomainServiceIdentity } from "../../core/contracts/kovi-domain-service.js";
import type { DomainServiceSigner } from "../../core/security/domain-service-signature.js";
import type { AuditService } from "../observability/audit-service.js";

export class KoviDomainToolFederation {
  constructor(
    private readonly tools: { get(name: string): ToolDefinition | undefined },
    private readonly verifier: Pick<DomainServiceSigner,"verify">,
    private readonly audit: AuditService | null = null,
    private readonly replayStore?: { consumeDomainIdentityNonce(identity: KoviDomainServiceIdentity): Promise<boolean> }
  ) {}

  async execute(identity: KoviDomainServiceIdentity, toolName: string, input: unknown, context: KoviContext) {
    if (!this.verifier.verify(identity)) throw new Error("Invalid or expired domain service identity.");
    if (this.replayStore && !(await this.replayStore.consumeDomainIdentityNonce(identity))) throw new Error("Domain service identity nonce has already been consumed.");
    if (identity.workspaceId !== context.workspaceId || identity.userId !== context.userId) {
      throw new Error("Domain service identity does not match the active KOVI context.");
    }
    if (!identity.allowedTools.includes(toolName)) throw new Error("Tool is not authorized for this domain identity.");
    const tool = this.tools.get(toolName);
    if (!tool) throw new Error("KOVI domain tool not found.");
    if (tool.domain !== identity.domain) throw new Error("Tool domain does not match service identity.");
    if (tool.requiresConfirmation) throw new Error("Federated execution only permits non-confirmation domain tools.");
    for (const permission of tool.requiredPermissions) {
      if (!identity.permissions.includes(permission)) throw new Error("Domain identity is missing permission: " + permission);
    }
    const validated = tool.validate(input);
    try {
      const result = await tool.execute(validated, context);
      await this.audit?.log(context,{action:"execute",resourceType:"domain_tool",success:true,metadata:{tool:toolName,domain:identity.domain,service:identity.service,identityNonce:identity.nonce}}).catch(()=>undefined);
      return result;
    } catch (error) {
      await this.audit?.log(context,{action:"execute",resourceType:"domain_tool",success:false,metadata:{tool:toolName,domain:identity.domain,service:identity.service,identityNonce:identity.nonce,error:error instanceof Error?error.message:"unknown"}}).catch(()=>undefined);
      throw error;
    }
  }
}
