---
id: dk-c7aec80e
type: bug
created: 2026-11-07
status: done
since: 2026-12-22
area:
priority: P2
rank: zzzzzn
parent:
fixes: []
blocked_by: []
relates: []
---
# SlowFall GameTest withThresholdZeroStairsFloat fails

Seen on build-host 2026-11-07 (job j-mw64rjbwfc20e5a4, main bac93d5): SlowFallGameTests.withThresholdZeroStairsFloat — 'vanilla Slow Falling should float down stairs, but the longest air time was 4 ticks'. 139/140 GameTests pass. Not checked whether it predates 0.13.0. Acceptance: test passes or is corrected with a stated reason.

## Notes

### 2026-12-22T09:06:39.918Z · open · agent

Sweep 2026-12-22: done. 0.14.0 release records all 156 GameTests passing including this one (docs/releases/0.14.0.md:19). Independently re-checked.
