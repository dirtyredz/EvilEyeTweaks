---
id: dk-8a3d4d0d
type: task
created: 2026-11-06
status: todo
since: 2026-11-06
area: tests
priority: P2
rank: zzzzz
parent:
fixes: []
blocked_by: []
relates: []
---
# Delete the test-only StorageIntegrations facade

From the 0.12.0 sign-off. `StorageIntegrations.available/prepare/open` only call through to `StorageRules`; `available` has no callers and the other two are used only by storageGameTest. Point the contract tests at `StorageRules`, delete the three methods, and update the STRUCTURE.md description.
