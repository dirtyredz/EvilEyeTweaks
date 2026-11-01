# STRUCTURE - Evil Eye Tweaks

<!-- Last full review: never -->

Code map. Behaviour: [FEATURES.md](FEATURES.md). Design: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Layout

- `src/main/java/io/github/dirtyredz/evileyetweaks/` — mod bootstrap (`EvilEyeTweaks.java`): registration only
- `src/main/java/io/github/dirtyredz/evileyetweaks/config/` — the common config spec and immutable settings snapshots
- `src/main/java/io/github/dirtyredz/evileyetweaks/furnace/` — forced-fuel policy and its menu adapter
- `src/main/java/io/github/dirtyredz/evileyetweaks/furnace/mixin/` — furnace mixin package; nothing else may live here
- `src/main/java/io/github/dirtyredz/evileyetweaks/doors/` — door classification, graph policy, propagation, mutation, guards and trigger handlers
- `src/main/java/io/github/dirtyredz/evileyetweaks/doors/mixin/` — door mixin package (hand, villager seams, trapdoor accessor); nothing else may live here
- `src/main/java/io/github/dirtyredz/evileyetweaks/pickup/` — pick-up receipt policy, producer and payload
- `src/main/java/io/github/dirtyredz/evileyetweaks/food/` — food snapshot value, producer and payload
- `src/main/java/io/github/dirtyredz/evileyetweaks/network/` — payload protocol registration
- `src/main/java/io/github/dirtyredz/evileyetweaks/integration/` — inter-mod sinks that hand payload data to client mods
- `src/main/resources/` — `META-INF/neoforge.mods.toml`, one mixin config per feature, the `fuelgoeshere:forced_fuels` tag, lang
- `src/test/java/io/github/dirtyredz/evileyetweaks/` — pure JUnit tests (`furnace/`, `doors/`, `pickup/`, `food/`)
- `src/gameTest/java/io/github/dirtyredz/evileyetweaks/` — NeoForge GameTests (`GameTestFixtures` at the root, `furnace/`, `doors/`, `pickup/`, `food/`); never in the release jar
- `src/gameTest/resources/` — GameTest structures (`empty`, `plot`) and test-only coal cooking recipes
- `docs/` — architecture, decisions, gotchas, upstream contracts, release notes
- `.github/`, `.ci/`, `gradle/`, `gradlew*`, `.gitattributes`, `.gitignore`, `tools/test-world/datapack/` — synced workspace tooling; edit `tools/mod-template/` in the workspace and sync

## Components

| Component | Files | Responsibility |
|---|---|---|
| Bootstrap | `EvilEyeTweaks` | Register config and event listeners; no feature logic |
| Config | `config/TweaksConfig`, `FurnaceSettings`, `DoorSettings`, `PickupSettings`, `FoodSettings` | Spec, load/reload, immutable snapshots; test override hooks used only by GameTest batches |
| Fuel policy | `furnace/ForcedFuelPolicy` | Pure routing decision table |
| Fuel adapter | `furnace/FurnaceRoutingHooks`, `furnace/mixin/AbstractFurnaceMenuMixin` | Wrap only the `canSmelt` call inside `quickMoveStack`; never move items |
| Door model | `doors/DoorCategory`, `DoorDescriptor`, `DoorClassifier` | Supported classes, settings filter, blacklist, upper-half normalization, hand-openable check |
| Door graph | `doors/DoorGraphPolicy` | Pure neighbourhoods, strict radius, iterative traversal |
| Propagation | `doors/DoorPropagationService`, `DoorMutationAdapter`, `DoorOperationGuard` | Loaded-world reads, per-family mutation, per-level re-entry guard |
| Pick-up receipts | `pickup/PickupReceiptPolicy`, `PickupReceiptProducer`, `PickupReceiptPayload` | Pure absorbed-amount rule; Pre-event bracket; optional payload |
| Food snapshots | `food/FoodSnapshot`, `FoodSnapshotProducer`, `FoodSnapshotPayload` | Change test; per-player last-sent; optional payload |
| Protocol and hand-off | `network/TweaksNetwork`, `integration/ClientSinks` | Optional payload registration; inter-mod sinks for client mods |
| Triggers | `doors/ManualDoorHandler`, `RedstoneDoorHandler`, `RedstoneTransitionTracker`, `doors/mixin/*` | Hand, villager and redstone entry points; level-scoped redstone transitions |

## Dependency direction

`mixin` -> trigger handlers -> `DoorPropagationService` -> classifier / graph / mutation -> `config`.
`DoorGraphPolicy`, `DoorOperationGuard`, `RedstoneTransitionTracker`, `ForcedFuelPolicy`,
`PickupReceiptPolicy` and `FoodSnapshot` import no world state and are unit-tested directly. Payload
handlers -> `integration/ClientSinks` -> sinks registered by client mods (no compile dependency).
