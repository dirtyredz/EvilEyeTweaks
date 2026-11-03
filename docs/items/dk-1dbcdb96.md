---
id: dk-1dbcdb96
type: task
created: 2026-11-02
status: done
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
The owner authorized online dependency resolution for the gate follow-up. With GRADLE_USER_HOME at the default ~/.gradle and BelowNormal priority, gradlew.bat --no-daemon test build verifyReleaseJar passed (158 tests, zero failures/errors; 197 release classes) and gradlew.bat --no-daemon runGameTestServer passed all 116 required GameTests. No production fix was needed after resolving the hosted dependencies.

Strengthened tests cover full request/state codecs through 108 and rejection at 109/negative lengths, provider/factory sender and shape policy, all factory/player/channel combinations, physical menus at 27/45/54/81/108, directional item/count conservation and successful use of a fresh reopen token. Temporarily restoring the old three consuming IMC passes made consumingQueueDispatchesAllContractsExactlyOnce fail on the missing settings sink; restoring production passed the final gate. The mutation was restored byte-for-byte. Logs and mutation evidence are in build/gate-initial.log, build/gate-final.log, build/gametest-gate.log and build/imc-regression-*.

Release jar: build/libs/evileye_tweaks-1.21.1-neoforge-0.10.0.jar; SHA-256 4c52b26e5e96e08a9493a52d56f8c6a7cc699eafded5ae1a70b9130b0ab57351. The physical menu fixture is not a live Iron Chests integration claim; paired-client/in-game acceptance remains outside this gate. No client, instance write, pack edit, push or merge. Gradle --stop reported no running daemons.