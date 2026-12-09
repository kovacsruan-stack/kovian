import { describe, expect, it } from 'vitest'
import { PHASES, SPECIALTY_TO_AGENT } from '../src/application/projects/project-orchestration-service.js'

describe('project orchestration contracts', () => {
  it('maps every orchestration specialty to a registered specialist', () => {
    for (const phase of PHASES) {
      expect(SPECIALTY_TO_AGENT.get(phase.specialty)).toBeTruthy()
    }
  })

  it('keeps orchestration phases ordered from discovery to maintenance', () => {
    expect(PHASES.map((phase) => phase.phase)).toEqual([
      'DISCOVERY',
      'SPECIFICATION',
      'PLANNING',
      'BUILD',
      'VERIFY',
      'SECURITY',
      'DELIVERY',
      'MAINTENANCE',
    ])
    expect(PHASES.map((phase) => phase.trigger)).toEqual(['DISCOVERY','SPECIFICATION','PLANNING','BUILD','VERIFY','SECURITY','DELIVERY','MAINTENANCE'])
  })

  it('uses dedicated agents for high-risk verification, security and delivery phases', () => {
    expect(SPECIALTY_TO_AGENT.get('qa')).toBe('kovi-qa')
    expect(SPECIALTY_TO_AGENT.get('security')).toBe('kovi-security')
    expect(SPECIALTY_TO_AGENT.get('devops')).toBe('kovi-release')
  })
})
