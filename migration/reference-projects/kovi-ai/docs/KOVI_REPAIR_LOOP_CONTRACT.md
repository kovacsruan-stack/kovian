# KOVI Repair Loop Contract

## Trigger
A failed deterministic validation check may create a repair candidate.

## Required context
- project
- workspace/worktree
- commit
- failed check
- output excerpt
- acceptance criteria
- prior repair count

## Repair rules
- repair runs inside the governed project sandbox;
- protected paths remain protected;
- production execution is forbidden;
- every repair creates evidence;
- every repair increments the cycle counter;
- maximum cycles are defined by project policy;
- after the limit, status becomes HUMAN_REVIEW_REQUIRED.

## Revalidation
A repair is successful only when the failed gate passes again and no new blocking gate is introduced.

## No false completion
The agent cannot mark a failed project as complete merely because a patch was produced.
