import type { SupabaseClient } from "@supabase/supabase-js";
import { AuthorizationError, ValidationError } from "../../core/errors.js";
import type { KoviContext } from "../../core/types.js";
import type { AgentRegistry } from "../agents/agent-registry.js";

export type OrchestrationTrigger =
  | "DISCOVERY"
  | "SPECIFICATION"
  | "PLANNING"
  | "BUILD"
  | "VERIFY"
  | "SECURITY"
  | "DELIVERY"
  | "MAINTENANCE";

export type AssignmentStatus =
  | "ASSIGNED"
  | "ACTIVE"
  | "BLOCKED"
  | "COMPLETED"
  | "CANCELLED";

export const PHASES: readonly { phase: string; specialty: string; trigger: OrchestrationTrigger }[] = [
  { phase: "DISCOVERY", specialty: "architect", trigger: "DISCOVERY" },
  { phase: "SPECIFICATION", specialty: "product", trigger: "SPECIFICATION" },
  { phase: "PLANNING", specialty: "architect", trigger: "PLANNING" },
  { phase: "BUILD", specialty: "developer", trigger: "BUILD" },
  { phase: "VERIFY", specialty: "qa", trigger: "VERIFY" },
  { phase: "SECURITY", specialty: "security", trigger: "SECURITY" },
  { phase: "DELIVERY", specialty: "devops", trigger: "DELIVERY" },
  { phase: "MAINTENANCE", specialty: "operations", trigger: "MAINTENANCE" },
];

export const SPECIALTY_TO_AGENT = new Map<string, string>([
  ["architect", "kovi-architect"],
  ["product", "kovi-assistant"],
  ["developer", "kovi-dev"],
  ["qa", "kovi-qa"],
  ["security", "kovi-security"],
  ["devops", "kovi-release"],
  ["operations", "kovi-automation"],
]);

export class ProjectOrchestrationService {
  constructor(
    private readonly db: SupabaseClient,
    private readonly agents: AgentRegistry,
  ) {}

  private async assertMember(context: KoviContext, write = false) {
    const { data, error } = await this.db
      .schema("kovi")
      .from("workspace_members")
      .select("role")
      .eq("workspace_id", context.workspaceId)
      .eq("user_id", context.userId);

    if (error) throw new Error("Unable to load orchestration permissions: " + error.message);

    const roles = (data ?? []).map((row) => String(row.role));
    if (!roles.length) throw new AuthorizationError("Workspace membership required.");

    if (write && !roles.some((role) => ["owner", "admin", "manager"].includes(role))) {
      throw new AuthorizationError(
        "Orchestration management requires owner, admin or manager access.",
      );
    }
  }

  private phase(index: number) {
    return PHASES[index];
  }

  private phaseIndex(phase: string | null | undefined) {
    const index = PHASES.findIndex((item) => item.phase === phase);
    return index >= 0 ? index : 0;
  }

  private async project(context: KoviContext, projectId: string) {
    const { data, error } = await this.db
      .schema("kovi")
      .from("projects")
      .select("id,name,repository,default_branch,status")
      .eq("id", projectId)
      .eq("workspace_id", context.workspaceId)
      .maybeSingle();

    if (error) throw new Error("Unable to load orchestration project: " + error.message);
    if (!data) throw new ValidationError("Project not found.");
    return data;
  }

  async start(
    context: KoviContext,
    input: { projectId: string; triggerType: OrchestrationTrigger },
  ) {
    await this.assertMember(context, true);
    const project = await this.project(context, input.projectId);

    const { data: existing, error: existingError } = await this.db
      .schema("kovi")
      .from("project_orchestration_runs")
      .select("*")
      .eq("project_id", project.id)
      .eq("workspace_id", context.workspaceId)
      .in("status", ["QUEUED", "RUNNING", "BLOCKED"])
      .order("created_at", { ascending: false })
      .limit(1)
      .maybeSingle();

    if (existingError) {
      throw new Error("Unable to inspect active orchestration: " + existingError.message);
    }
    if (existing) {
      const { data: assignment, error: assignmentError } = await this.db
        .schema("kovi")
        .from("project_agent_assignments")
        .select("*")
        .eq("workspace_id", context.workspaceId)
        .eq("project_id", project.id)
        .eq("metadata->>runId", existing.id)
        .order("created_at", { ascending: false })
        .limit(1)
        .maybeSingle();
      if (assignmentError) throw new Error("Unable to load existing orchestration assignment: " + assignmentError.message);
      return { run: existing, assignment: assignment ?? null };
    }

    const startPhaseIndex = Math.max(
      0,
      PHASES.findIndex((phase) => phase.trigger === input.triggerType),
    );
    const firstPhase = this.phase(startPhaseIndex);

    const { data: run, error } = await this.db
      .schema("kovi")
      .from("project_orchestration_runs")
      .insert({
        project_id: project.id,
        workspace_id: context.workspaceId,
        trigger_type: input.triggerType,
        status: "QUEUED",
        current_phase: firstPhase.phase,
        active_agent_id: null,
        input_artifact_ids: [],
        output_artifact_ids: [],
      })
      .select("*")
      .single();

    if (error) {
      if (error.code === "23505") {
        const { data: concurrent, error: concurrentError } = await this.db
          .schema("kovi")
          .from("project_orchestration_runs")
          .select("*")
          .eq("project_id", project.id)
          .eq("workspace_id", context.workspaceId)
          .in("status", ["QUEUED", "RUNNING", "BLOCKED"])
          .order("created_at", { ascending: false })
          .limit(1)
          .maybeSingle();
        if (concurrentError) {
          throw new Error("Unable to recover concurrent orchestration start: " + concurrentError.message);
        }
        if (concurrent) {
          const { data: assignment, error: assignmentError } = await this.db
            .schema("kovi")
            .from("project_agent_assignments")
            .select("*")
            .eq("workspace_id", context.workspaceId)
            .eq("project_id", project.id)
            .eq("metadata->>runId", concurrent.id)
            .order("created_at", { ascending: false })
            .limit(1)
            .maybeSingle();
          if (assignmentError) throw new Error("Unable to load concurrent orchestration assignment: " + assignmentError.message);
          return { run: concurrent, assignment: assignment ?? null };
        }
      }
      throw new Error("Unable to create orchestration run: " + error.message);
    }

    const assignment = await this.createAssignment(context, run.id, project, startPhaseIndex);
    return { run, assignment };
  }

  async get(context: KoviContext, runId: string) {
    await this.assertMember(context);

    const { data: run, error } = await this.db
      .schema("kovi")
      .from("project_orchestration_runs")
      .select("*")
      .eq("id", runId)
      .eq("workspace_id", context.workspaceId)
      .maybeSingle();

    if (error) throw new Error("Unable to load orchestration run: " + error.message);
    if (!run) throw new ValidationError("Orchestration run not found.");

    const [assignments, artifacts] = await Promise.all([
      this.db
        .schema("kovi")
        .from("project_agent_assignments")
        .select("*")
        .eq("project_id", run.project_id)
        .eq("workspace_id", context.workspaceId)
        .order("priority")
        .order("created_at"),
      this.db
        .schema("kovi")
        .from("project_artifacts")
        .select("id,kind,name,version,checksum,created_at")
        .eq("project_id", run.project_id)
        .eq("workspace_id", context.workspaceId)
        .order("created_at", { ascending: false }),
    ]);

    if (assignments.error) throw new Error("Unable to load agent assignments: " + assignments.error.message);
    if (artifacts.error) throw new Error("Unable to load orchestration artifacts: " + artifacts.error.message);

    return {
      run,
      assignments: assignments.data ?? [],
      artifacts: artifacts.data ?? [],
    };
  }

  async list(context: KoviContext, projectId: string, limit = 50) {
    await this.assertMember(context);
    await this.project(context, projectId);

    const { data, error } = await this.db
      .schema("kovi")
      .from("project_orchestration_runs")
      .select("*")
      .eq("project_id", projectId)
      .eq("workspace_id", context.workspaceId)
      .order("created_at", { ascending: false })
      .limit(Math.min(Math.max(limit, 1), 100));

    if (error) throw new Error("Unable to list orchestration runs: " + error.message);
    return data ?? [];
  }

  async claimAssignment(context: KoviContext, assignmentId: string) {
    await this.assertMember(context, true);

    const { data, error } = await this.db
      .schema("kovi")
      .from("project_agent_assignments")
      .update({
        status: "ACTIVE",
        updated_at: new Date().toISOString(),
      })
      .eq("id", assignmentId)
      .eq("workspace_id", context.workspaceId)
      .eq("status", "ASSIGNED")
      .select("*")
      .maybeSingle();

    if (error) throw new Error("Unable to activate agent assignment: " + error.message);
    if (!data) throw new ValidationError("Assignment is unavailable or was already claimed.");

    await this.db
      .schema("kovi")
      .from("project_orchestration_runs")
      .update({
        status: "RUNNING",
        active_agent_id: data.agent_id,
        started_at: new Date().toISOString(),
        updated_at: new Date().toISOString(),
      })
      .eq("id", data.metadata?.runId ?? "")
      .eq("workspace_id", context.workspaceId);

    return data;
  }

  async completeAssignment(
    context: KoviContext,
    assignmentId: string,
    input: {
      status: Extract<AssignmentStatus, "COMPLETED" | "BLOCKED" | "CANCELLED">;
      outputArtifactId?: string;
      metadata?: Record<string, unknown>;
      errorSummary?: string;
    },
  ) {
    await this.assertMember(context, true);

    const { data: assignment, error: assignmentError } = await this.db
      .schema("kovi")
      .from("project_agent_assignments")
      .select("*")
      .eq("id", assignmentId)
      .eq("workspace_id", context.workspaceId)
      .maybeSingle();

    if (assignmentError) throw new Error("Unable to load agent assignment: " + assignmentError.message);
    if (!assignment) throw new ValidationError("Agent assignment not found.");

    const metadata = {
      ...(assignment.metadata && typeof assignment.metadata === "object" ? assignment.metadata : {}),
      ...(input.metadata ?? {}),
    };

    const { data: updated, error } = await this.db
      .schema("kovi")
      .from("project_agent_assignments")
      .update({
        status: input.status,
        output_artifact_id: input.outputArtifactId ?? assignment.output_artifact_id,
        metadata,
        updated_at: new Date().toISOString(),
      })
      .eq("id", assignmentId)
      .eq("workspace_id", context.workspaceId)
      .eq("status", "ACTIVE")
      .select("*")
      .maybeSingle();

    if (error) throw new Error("Unable to complete agent assignment: " + error.message);
    if (!updated) {
      if (assignment.status === input.status) {
        const { data: existingRun, error: existingRunError } = await this.db
          .schema("kovi")
          .from("project_orchestration_runs")
          .select("*")
          .eq("id", String(metadata.runId ?? ""))
          .eq("workspace_id", context.workspaceId)
          .maybeSingle();
        if (existingRunError) throw new Error("Unable to load orchestration run: " + existingRunError.message);
        if (!existingRun) throw new ValidationError("Orchestration run not found for assignment.");
        return { assignment, run: existingRun, nextAssignment: null };
      }
      throw new ValidationError("Assignment is no longer active and cannot be completed with a different status.");
    }

    const { data: run, error: runError } = await this.db
      .schema("kovi")
      .from("project_orchestration_runs")
      .select("*")
      .eq("id", String(metadata.runId ?? ""))
      .eq("workspace_id", context.workspaceId)
      .maybeSingle();

    if (runError) throw new Error("Unable to load orchestration run: " + runError.message);
    if (!run) throw new ValidationError("Orchestration run not found for assignment.");

    if (input.status !== "COMPLETED") {
      const { data: failedRun, error: failedRunError } = await this.db
        .schema("kovi")
        .from("project_orchestration_runs")
        .update({
          status: input.status === "BLOCKED" ? "BLOCKED" : "CANCELLED",
          active_agent_id: null,
          error_summary: input.errorSummary ?? null,
          finished_at: input.status === "CANCELLED" ? new Date().toISOString() : null,
          updated_at: new Date().toISOString(),
        })
        .eq("id", run.id)
        .eq("workspace_id", context.workspaceId)
        .select("*")
        .single();

      if (failedRunError) throw new Error("Unable to update orchestration state: " + failedRunError.message);
      return { assignment: updated, run: failedRun, nextAssignment: null };
    }

    const nextIndex = this.phaseIndex(run.current_phase) + 1;
    if (nextIndex >= PHASES.length) {
      const { data: completedRun, error: completedRunError } = await this.db
        .schema("kovi")
        .from("project_orchestration_runs")
        .update({
          status: "SUCCEEDED",
          active_agent_id: null,
          finished_at: new Date().toISOString(),
          updated_at: new Date().toISOString(),
          ...(input.outputArtifactId
            ? { output_artifact_ids: [...(Array.isArray(run.output_artifact_ids) ? run.output_artifact_ids : []), input.outputArtifactId] }
            : {}),
        })
        .eq("id", run.id)
        .eq("workspace_id", context.workspaceId)
        .select("*")
        .single();

      if (completedRunError) throw new Error("Unable to complete orchestration run: " + completedRunError.message);
      return { assignment: updated, run: completedRun, nextAssignment: null };
    }

    const project = await this.project(context, run.project_id);
    const nextAssignment = await this.createAssignment(context, run.id, project, nextIndex);

    const { data: advancedRun, error: advancedRunError } = await this.db
      .schema("kovi")
      .from("project_orchestration_runs")
      .update({
        status: "QUEUED",
        current_phase: PHASES[nextIndex].phase,
        active_agent_id: null,
        ...(input.outputArtifactId
          ? { output_artifact_ids: [...(Array.isArray(run.output_artifact_ids) ? run.output_artifact_ids : []), input.outputArtifactId] }
          : {}),
        updated_at: new Date().toISOString(),
      })
      .eq("id", run.id)
      .eq("workspace_id", context.workspaceId)
      .select("*")
      .single();

    if (advancedRunError) throw new Error("Unable to advance orchestration run: " + advancedRunError.message);

    return { assignment: updated, run: advancedRun, nextAssignment };
  }

  private async createAssignment(
    context: KoviContext,
    runId: string,
    project: { id: string; name: string; repository: string | null; default_branch: string | null },
    phaseIndex: number,
  ) {
    const phase = this.phase(phaseIndex);
    const agentId = SPECIALTY_TO_AGENT.get(phase.specialty) ?? "kovi-dev";
    const agent = this.agents.get(agentId);

    if (!agent || !agent.enabled) {
      throw new ValidationError("No enabled agent is registered for orchestration specialty: " + phase.specialty);
    }

    const { data, error } = await this.db
      .schema("kovi")
      .from("project_agent_assignments")
      .insert({
        project_id: project.id,
        workspace_id: context.workspaceId,
        agent_id: agent.id,
        specialty: phase.specialty,
        phase: phase.phase,
        status: "ASSIGNED",
        priority: phaseIndex * 10,
        assigned_by: context.userId,
        metadata: {
          runId,
          phaseIndex,
          trigger: phase.trigger,
          projectName: project.name,
          repository: project.repository,
          branch: project.default_branch,
        },
      })
      .select("*")
      .single();

    if (error) throw new Error("Unable to create agent assignment: " + error.message);
    return data;
  }
}
