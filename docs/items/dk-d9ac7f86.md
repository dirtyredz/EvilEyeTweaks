---
id: dk-d9ac7f86
type: task
created: 2026-11-05
status: todo
since: 2026-11-05
area:
priority: P2
rank: zzn
parent:
fixes: []
blocked_by: []
relates: []
---
# Introduce an ImcContracts table for inter-mod message names and shapes


`integration/ClientSinks` has three unchecked casts when accepting sink suppliers, and IMC method names are a mix of constants and string literals across seven files (`InterModMessages`, the client bridges, `CosmeticArmorImportBridge`, `SettingsClientBridge`...).

**Why:** a renamed or mistyped method name or a changed supplier type fails silently at runtime; there is no single place that lists the contract.

**Direction:** one `ImcContracts` table (name, direction, supplier type, checked accept) used by every sender and by `InterModMessages`. `ImcQueueTest` already asserts the single lifecycle consumer; extend it to the table. Wire names must not change.

**Files:** `integration/InterModMessages.java`, `ClientSinks.java`, `integration/client/*`, `integration/migration/CosmeticArmorImportBridge.java`, `integration/settings/SettingsClientBridge.java`.
