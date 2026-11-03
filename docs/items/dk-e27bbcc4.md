---
id: dk-e27bbcc4
type: feature
created: 2026-11-03
status: done
since: 2026-11-03
area:
priority: P1
rank: t
parent:
fixes: []
blocked_by: []
relates: []
---
# Add negotiated matching inventory transfers

Implement matching item+component transfers with merge-first placement, optional v2 negotiation and legacy ALL compatibility. Preserve safeguards/adapters. Bump to 0.11.0; verify planner red-to-green, fast gate and GameTests.

Verified: 163 unit tests, fast gate and release jar verification pass; all 117 required GameTests pass. Both gates used cached dependencies at BelowNormal. Version 0.11.0. Legacy request codec is unchanged; matching/all cover both directions, components, merge-first overflow and conservation.
