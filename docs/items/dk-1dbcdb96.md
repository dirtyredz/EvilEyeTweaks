---
id: dk-1dbcdb96
type: task
created: 2026-11-02
status: todo
since: 2026-11-02
area:
priority: P1
rank: n
parent:
fixes: []
blocked_by: []
relates: []
---
# Repair Stable IMC dispatch and Iron Chests storage

Implement the authorized Stable Tweaks batch: one incoming dispatcher for equipment, pickup/food/cosmetic and settings provider/sink IMC; structural plain-storage classification with exact inspected Iron Chests ordinary/trapped backings; shared 108-index codec/classifier bound; Dirt exclusion and Dank adapter-only behavior. Add mixed-queue, topology, codec and server mutation/conservation regressions, bump the minor version, run release gates and GameTests, and commit only this branch without publishing.

Implementation is present, but release verification is blocked by missing offline Gradle artifacts curse.maven:dank-storage-335673:7539725 and top.theillusivec4.curios:curios-neoforge:9.5.1+1.21.1. No downloads are authorized. The standalone cached-JUnit run passed all three StorageTopologyTest cases. The full compile, mixed-queue/codec suites and server GameTests remain unverified; no release jar was produced. Resume the documented gate and GameTests once the hosted dependency cache is available.
