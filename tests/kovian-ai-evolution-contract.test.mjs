import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync, existsSync } from "node:fs";

test("V41 migration creates tables, indexes, and FORCE RLS for physical assessments and AI evolution", () => {
  const migrationPath = new URL("../apps/api/src/main/resources/db/migration/V41__kovian_ai_physical_evaluation_and_evolution.sql", import.meta.url);
  assert.ok(existsSync(migrationPath), "V41 migration file must exist");

  const sql = readFileSync(migrationPath, "utf8");
  assert.match(sql, /CREATE TABLE IF NOT EXISTS public\.trainer_anamnesis/);
  assert.match(sql, /CREATE TABLE IF NOT EXISTS public\.trainer_assessment_tokens/);
  assert.match(sql, /CREATE TABLE IF NOT EXISTS public\.trainer_ai_recommendations/);
  assert.match(sql, /CREATE TABLE IF NOT EXISTS public\.trainer_evolution_reports/);

  // Added circumferences and photos
  assert.match(sql, /ADD COLUMN IF NOT EXISTS abdomen_cm/);
  assert.match(sql, /ADD COLUMN IF NOT EXISTS arm_right_cm/);
  assert.match(sql, /ADD COLUMN IF NOT EXISTS arm_left_cm/);
  assert.match(sql, /ADD COLUMN IF NOT EXISTS thigh_right_cm/);
  assert.match(sql, /ADD COLUMN IF NOT EXISTS thigh_left_cm/);
  assert.match(sql, /ADD COLUMN IF NOT EXISTS photos_consent/);

  // RLS and FORCE RLS enforcement
  assert.match(sql, /ALTER TABLE public\.trainer_anamnesis ENABLE ROW LEVEL SECURITY/);
  assert.match(sql, /ALTER TABLE public\.trainer_anamnesis FORCE ROW LEVEL SECURITY/);
  assert.match(sql, /ALTER TABLE public\.trainer_assessment_tokens ENABLE ROW LEVEL SECURITY/);
  assert.match(sql, /ALTER TABLE public\.trainer_assessment_tokens FORCE ROW LEVEL SECURITY/);
  assert.match(sql, /ALTER TABLE public\.trainer_ai_recommendations ENABLE ROW LEVEL SECURITY/);
  assert.match(sql, /ALTER TABLE public\.trainer_ai_recommendations FORCE ROW LEVEL SECURITY/);
  assert.match(sql, /ALTER TABLE public\.trainer_evolution_reports ENABLE ROW LEVEL SECURITY/);
  assert.match(sql, /ALTER TABLE public\.trainer_evolution_reports FORCE ROW LEVEL SECURITY/);

  // Multi-tenant isolation policy
  assert.match(sql, /tenant_isolation_trainer_anamnesis/);
  assert.match(sql, /tenant_isolation_trainer_ai_recommendations/);
  assert.match(sql, /NULLIF\(current_setting\('kovian\.tenant_id', true\), ''\)::uuid/);
});

test("Analytics engine and AI service enforce deterministic calculations and 10 recommendation fields", () => {
  const engineSrc = readFileSync(new URL("../apps/api/src/main/java/com/kovian/api/trainer/PhysicalEvolutionAnalyticsEngine.java", import.meta.url), "utf8");
  assert.match(engineSrc, /compareAssessments/);
  assert.match(engineSrc, /interpretWeightChange/);
  assert.match(engineSrc, /AttentionPriority/);
  assert.match(engineSrc, /URGENT/);

  const aiSrc = readFileSync(new URL("../apps/api/src/main/java/com/kovian/api/trainer/KovianAiPhysicalEvolutionService.java", import.meta.url), "utf8");
  assert.match(aiSrc, /generateEvolutionAnalysis/);
  assert.match(aiSrc, /generateRecommendation/);
  assert.match(aiSrc, /currentWorkoutSummary/);
  assert.match(aiSrc, /problemOpportunity/);
  assert.match(aiSrc, /evidence/);
  assert.match(aiSrc, /suggestion/);
  assert.match(aiSrc, /rationale/);
  assert.match(aiSrc, /expectedBenefit/);
  assert.match(aiSrc, /risksLimitations/);
  assert.match(aiSrc, /confidenceLevel/);
});

test("Assessment token service and public form enforce single use, SHA-256 hashing, and no student portal", () => {
  const tokenSrc = readFileSync(new URL("../apps/api/src/main/java/com/kovian/api/trainer/AssessmentTokenService.java", import.meta.url), "utf8");
  assert.match(tokenSrc, /issueToken/);
  assert.match(tokenSrc, /validateToken/);
  assert.match(tokenSrc, /consumeToken/);
  assert.match(tokenSrc, /form_type = \?/);
  assert.match(tokenSrc, /expires_at > now\(\)/);
  assert.match(tokenSrc, /Duration\.ofMinutes\(5\)/);
  assert.match(tokenSrc, /Duration\.ofDays\(30\)/);
  assert.match(tokenSrc, /MessageDigest\.getInstance\("SHA-256"\)/);

  const publicCtrl = readFileSync(new URL("../apps/api/src/main/java/com/kovian/api/trainer/PublicAssessmentController.java", import.meta.url), "utf8");
  assert.match(publicCtrl, /@RequestMapping\("\/api\/public\/assessment-forms"\)/);
  assert.match(publicCtrl, /submitAnamnesis/);
  assert.match(publicCtrl, /submitCheckin/);
  assert.match(publicCtrl, /consumeToken\(validation\.tokenId\(\), "ANAMNESIS"\)/);
  assert.match(publicCtrl, /consumeToken\(validation\.tokenId\(\), "CHECKIN"\)/);
  assert.match(publicCtrl, /HttpStatus\.CONFLICT/);
  assert.match(publicCtrl, /Cache-Control/);
  assert.match(publicCtrl, /no-store/);
});

test("Trainer recommendation service enforces human-in-the-loop approval workflow", () => {
  const recService = readFileSync(new URL("../apps/api/src/main/java/com/kovian/api/trainer/TrainerRecommendationService.java", import.meta.url), "utf8");
  assert.match(recService, /createPendingRecommendation/);
  assert.match(recService, /approve/);
  assert.match(recService, /editAndApprove/);
  assert.match(recService, /reject/);
  assert.match(recService, /markApplied/);
  assert.match(recService, /status = 'APPROVED'/);
  assert.match(recService, /status = 'EDITED_AND_APPROVED'/);
  assert.match(recService, /status = 'REJECTED'/);
});

test("Frontend exports evolution API methods, mounts KovianAiEvolutionPanel and public assessment route", () => {
  const apiTs = readFileSync(new URL("../src/lib/api.ts", import.meta.url), "utf8");
  assert.match(apiTs, /export function getEvolutionOverview/);
  assert.match(apiTs, /export function listStudentsNeedingAttention/);
  assert.match(apiTs, /export function getStudentEvolutionComparison/);
  assert.match(apiTs, /export function generateAssessmentToken/);
  assert.match(apiTs, /export function approveAiRecommendation/);
  assert.match(apiTs, /export function editAndApproveAiRecommendation/);
  assert.match(apiTs, /export function rejectAiRecommendation/);
  assert.match(apiTs, /export function generateEvolutionReport/);
  assert.match(apiTs, /export async function submitPublicCheckin/);

  const panel = readFileSync(new URL("../src/components/KovianAiEvolutionPanel.tsx", import.meta.url), "utf8");
  assert.match(panel, /KOVIAN IA · Avaliação & Acompanhamento Studio RK/);
  assert.match(panel, /Triage & Alunos em Atenção/);
  assert.match(panel, /Recomendações da IA \(Aprovação\)/);
  assert.match(panel, /Links Públicos \(WhatsApp\)/);

  const authGate = readFileSync(new URL("../src/AuthGate.tsx", import.meta.url), "utf8");
  assert.match(authGate, /PublicAssessmentPage/);
  assert.match(authGate, /publicAssessmentMatch/);
  assert.match(authGate, /avaliacao|checkin|form/);
});
