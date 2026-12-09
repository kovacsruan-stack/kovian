export interface KoviCostLedger {
  toolCalls: number;
  retries: number;
  turns: number;
  costUnits: number;
  browserRuns: number;
  deployAttempts: number;
}

const COUNTER_KEYS = ['toolCalls', 'retries', 'turns', 'browserRuns', 'deployAttempts'] as const
const LEDGER_KEYS = [...COUNTER_KEYS, 'costUnits'] as const

function assertNonNegativeLedger(values: Partial<KoviCostLedger>, label: string): void {
  for (const key of LEDGER_KEYS) {
    const value = values[key]
    if (value == null) continue
    if (!Number.isFinite(value) || value < 0 || (key !== 'costUnits' && !Number.isSafeInteger(value))) {
      throw new RangeError(`${label}.${key} must be a finite non-negative${key === 'costUnits' ? ' number' : ' integer'}.`)
    }
  }
}

function assertCompleteLedger(values: KoviCostLedger, label: string): void {
  for (const key of LEDGER_KEYS) {
    if (typeof values[key] !== 'number') {
      throw new RangeError(label + '.' + key + ' must be provided as a number.')
    }
  }
  assertNonNegativeLedger(values, label)
}

export function addKoviCost(
  ledger: KoviCostLedger,
  delta: Partial<KoviCostLedger>,
): KoviCostLedger {
  assertCompleteLedger(ledger, 'ledger')
  assertNonNegativeLedger(delta, 'delta')
  const next: KoviCostLedger = {
    toolCalls: ledger.toolCalls + (delta.toolCalls ?? 0),
    retries: ledger.retries + (delta.retries ?? 0),
    turns: ledger.turns + (delta.turns ?? 0),
    costUnits: ledger.costUnits + (delta.costUnits ?? 0),
    browserRuns: ledger.browserRuns + (delta.browserRuns ?? 0),
    deployAttempts: ledger.deployAttempts + (delta.deployAttempts ?? 0),
  }
  assertNonNegativeLedger(next, 'result')
  return next
}
export function remainingKoviBudget(
  ledger: KoviCostLedger,
  policy: KoviCostLedger,
): KoviCostLedger {
  assertCompleteLedger(ledger, 'ledger')
  assertCompleteLedger(policy, 'policy')
  return {
    toolCalls: Math.max(0, policy.toolCalls - ledger.toolCalls),
    retries: Math.max(0, policy.retries - ledger.retries),
    turns: Math.max(0, policy.turns - ledger.turns),
    costUnits: Math.max(0, policy.costUnits - ledger.costUnits),
    browserRuns: Math.max(0, policy.browserRuns - ledger.browserRuns),
    deployAttempts: Math.max(0, policy.deployAttempts - ledger.deployAttempts),
  };
}
