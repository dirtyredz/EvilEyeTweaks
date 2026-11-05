---
id: dk-01db7ecf
type: task
created: 2026-11-05
status: todo
since: 2026-11-05
area:
priority: P2
rank: zn
parent:
fixes: []
blocked_by: []
relates: []
---
# Rename integration/settings or move SettingsClientBridge into integration/client


`integration/settings/` duplicates the name of the top-level `settings/` and holds one class, `SettingsClientBridge`. Several other integration folders also hold a single file (`dank/`, `essentials/`, `ironchests/`, `migration/`).

**Why:** the same name in two places reads as one concept; one-file folders add depth without grouping.

**Direction:** move `SettingsClientBridge` into `integration/client/` (it is a physical-client IMC bridge like the transfer and sort ones). Judge the other single-file folders separately; they are loader-gate seams, so keep them unless several merge naturally.

**Files:** `integration/settings/SettingsClientBridge.java`, `integration/client/`, STRUCTURE.md `## Layout`.
