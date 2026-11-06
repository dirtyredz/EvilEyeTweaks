---
id: dk-ecbf4951
type: task
created: 2026-11-06
status: todo
since: 2026-11-06
area: inventory
priority: P2
rank: zzzz
parent:
fixes: []
blocked_by: []
relates: []
---
# Give EquipmentMenuHandoff a single around(player, opening) call

From the 0.12.0 review (abstraction lens). The takeCarried, open, deliver sequence is written out in `BackpackSettingsReturn`, `EquipmentStorageTransitions` and `EquipmentMenus.open`. The cursor-moves-exactly-once invariant depends on each caller pairing the halves correctly. Add `EquipmentMenuHandoff.around(player, BooleanSupplier opening)`.
