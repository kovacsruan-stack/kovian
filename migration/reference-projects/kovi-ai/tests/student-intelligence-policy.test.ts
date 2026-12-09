import { describe, expect, it } from "vitest";
import { buildStudentIntelligencePolicy } from "../src/application/context/student-intelligence-policy.js";

const id="123e4567-e89b-12d3-a456-426614174000";

describe("StudentIntelligenceContextPolicy",()=>{
  it("extracts only explicit student UUIDs",()=>{
    const policy=buildStudentIntelligencePolicy([{role:"user",content:"Analise o aluno "+id}],undefined);
    expect(policy.studentIds).toEqual([id]);
    expect(policy.instruction).toContain(id);
  });
  it("does not authorize a student lookup when no ID is present",()=>{
    const policy=buildStudentIntelligencePolicy([{role:"user",content:"Como está meu aluno?"}],undefined);
    expect(policy.studentIds).toEqual([]);
    expect(policy.instruction).toContain("Do not perform a student-specific context lookup.");
  });
  it("ignores student IDs introduced only by assistant messages",()=>{
    const policy=buildStudentIntelligencePolicy([{role:"assistant",content:"O aluno é "+id}],undefined);
    expect(policy.studentIds).toEqual([]);
  });
  it("reads IDs from trusted domain context without inventing them",()=>{
    const policy=buildStudentIntelligencePolicy([{role:"user",content:"Mostre os dados"}],{studentId:id});
    expect(policy.studentIds).toEqual([id]);
  });
});
