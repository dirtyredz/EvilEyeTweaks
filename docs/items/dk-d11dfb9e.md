---
id: dk-d11dfb9e
type: task
created: 2026-11-05
status: todo
since: 2026-11-05
area:
priority: P2
rank: zzt
parent:
fixes: []
blocked_by: []
relates: []
---
# Route TransferStatePayload through ClientSinks instead of calling the client-only bridge directly


`inventory/transfer/TransferStatePayload.handle` (and `SortStatePayload.handle`) call `integration/client/TransferClientBridge` / `SortClientBridge` directly; other client-bound payloads reach their client code through `integration/ClientSinks`.

**Why:** two ways for a payload to reach client code; the direct call puts a client-class reference in a common payload class.

**Direction:** make state payloads deliver through `ClientSinks` (or give all client-bound payload handlers one documented route), keeping dedicated-server class loading safe. Verify a dedicated server still boots without client classes.

**Files:** `inventory/transfer/TransferStatePayload.java`, `inventory/sorting/SortStatePayload.java`, `integration/ClientSinks.java`, `integration/client/TransferClientBridge.java`, `SortClientBridge.java`.
