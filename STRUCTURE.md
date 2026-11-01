# STRUCTURE - Evil Eye Tweaks

<!-- Last full review: never -->

Code map. Behaviour: [FEATURES.md](FEATURES.md). Design: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Layout

- `src/main/java/io/github/dirtyredz/evileyetweaks/` — mod bootstrap (`EvilEyeTweaks.java`): registration only
- `src/main/java/io/github/dirtyredz/evileyetweaks/config/` — the common config spec and immutable settings snapshots
- `src/main/java/io/github/dirtyredz/evileyetweaks/inventory/` — grouping parent for menu and inventory features; no code of its own
- `src/main/java/io/github/dirtyredz/evileyetweaks/inventory/furnace/` — forced-fuel policy and its menu adapter
- `src/main/java/io/github/dirtyredz/evileyetweaks/inventory/furnace/mixin/` — furnace mixin package; nothing else may live here
- `src/main/java/io/github/dirtyredz/evileyetweaks/inventory/crafting/` — crafting-grid actions (0.5.0): grid detection, pure arrangement, operations, compression, last-craft refill, stack crafting, payload and dispatcher
- `src/main/java/io/github/dirtyredz/evileyetweaks/inventory/crafting/client/` — the client-side sender handed to Evil Eye Client; loaded only on a physical client
- `src/main/java/io/github/dirtyredz/evileyetweaks/doors/` — door classification, graph policy, propagation, mutation, guards and trigger handlers
- `src/main/java/io/github/dirtyredz/evileyetweaks/doors/mixin/` — door mixin package (hand, villager seams, trapdoor accessor); nothing else may live here
- `src/main/java/io/github/dirtyredz/evileyetweaks/pickup/` — pick-up receipt policy, producer and payload
- `src/main/java/io/github/dirtyredz/evileyetweaks/food/` — food snapshot value, producer and payload
- `src/main/java/io/github/dirtyredz/evileyetweaks/entity/` — entity rules (0.4.0), one package each: `attributes/` (startup limits), `pets/` (ownership, teleport search, travel, injured, shoulder), `experience/` (orb clumps, Clumps conversion), `despawn/` (rules, per-mob record, Let Me Despawn conversion)
- `src/main/java/io/github/dirtyredz/evileyetweaks/entity/*/mixin/` — each entity feature's mixin package; nothing else may live there
- `src/main/java/io/github/dirtyredz/evileyetweaks/world/` — world rules (0.4.0): `trees/` (scan, felling, leaf decay, toggle command), `time/` (day speed), `bedrock/` (flat bedrock policy)
- `src/main/java/io/github/dirtyredz/evileyetweaks/world/bedrock/mixin/` — the surface-rule mixin; nothing else may live here
- `src/main/java/io/github/dirtyredz/evileyetweaks/network/` — payload protocol registration
- `src/main/java/io/github/dirtyredz/evileyetweaks/integration/` — inter-mod sinks that hand payload data to client mods
- `src/main/resources/` — `META-INF/neoforge.mods.toml`, one mixin config per feature, the `fuelgoeshere:forced_fuels` tag, lang
- `src/test/java/io/github/dirtyredz/evileyetweaks/` — pure JUnit tests (`inventory/`, `doors/`, `pickup/`, `food/`, `entity/`, `world/`)
- `src/gameTest/java/io/github/dirtyredz/evileyetweaks/` — NeoForge GameTests (`GameTestFixtures` at the root, `inventory/`, `doors/`, `pickup/`, `food/`, `entity/`, `world/`); never in the release jar
- `src/gameTest/resources/` — GameTest structures (`empty`, `plot`) and test-only coal cooking recipes
- `docs/` — architecture, decisions, gotchas, upstream contracts, release notes
- `.github/`, `.ci/`, `gradle/`, `gradlew*`, `.gitattributes`, `.gitignore`, `tools/test-world/datapack/` — synced workspace tooling; edit `tools/mod-template/` in the workspace and sync

## Components

| Component | Files | Responsibility |
|---|---|---|
| Bootstrap | `EvilEyeTweaks` | Register config and event listeners; no feature logic |
| Config | `config/TweaksConfig`, one `*Settings` record per feature | Spec, load/reload, immutable snapshots; wave-4 records define their own section (nested `Spec`); test override hooks used only by GameTest batches |
| Fuel policy | `inventory/furnace/ForcedFuelPolicy` | Pure routing decision table |
| Fuel adapter | `inventory/furnace/FurnaceRoutingHooks`, `mixin/AbstractFurnaceMenuMixin` | Wrap only the `canSmelt` call inside `quickMoveStack`; never move items |
| Door model | `doors/DoorCategory`, `DoorDescriptor`, `DoorClassifier` | Supported classes, settings filter, blacklist, upper-half normalization, hand-openable check |
| Door graph | `doors/DoorGraphPolicy` | Pure neighbourhoods, strict radius, iterative traversal |
| Propagation | `doors/DoorPropagationService`, `DoorMutationAdapter`, `DoorOperationGuard` | Loaded-world reads, per-family mutation, per-level re-entry guard |
| Pick-up receipts | `pickup/PickupReceiptPolicy`, `PickupReceiptProducer`, `PickupReceiptPayload` | Pure absorbed-amount rule; Pre-event bracket; optional payload |
| Food snapshots | `food/FoodSnapshot`, `FoodSnapshotProducer`, `FoodSnapshotPayload` | Change test; per-player last-sent; optional payload |
| Protocol and hand-off | `network/TweaksNetwork`, `integration/ClientSinks` | Optional payload registration; inter-mod sinks for client mods and the crafting sender handed back |
| Crafting actions | `inventory/crafting/CraftingActions` (dispatcher), `CraftingGrid`, `GridArrangement` (pure), `GridOperations`, `Compression`, `LastCraft`, `ResultCrafting`, `CraftingActionPayload`, `client/CraftingSender` | Validate a client request against the open menu, then move items on the server |
| Attribute limits | `entity/attributes/AttributeLimit`, `AttributeLimits`, `mixin/RangedAttributeAccessor` | Pure entry parser; one-shot application at common setup |
| Pets | `entity/pets/PetRules` (pure), `PetOwnership`, `PetTeleportSearch`, `PetIndex`, `PetTravel`, `ChunkUnloadRescue`, `InjuredPets`, `ShoulderPets`, `Pets`; duck interfaces `TamablePet`, `PetTargetGoal`; `mixin/*` | Companion rules: follow eligibility, bounded landing search, per-level owned-mob index, portal/respawn travel, injured and shoulder rules |
| Orb clumps | `entity/experience/OrbValues` (pure), `OrbPickup`, `LegacyClumpsOrbData`, `ClumpedOrb`, `mixin/ExperienceOrbMixin` | Value-to-count clumps, one-touch payout with Mending, Clumps save conversion |
| Despawn | `entity/despawn/DespawnRules` (pure), `DespawnRecord`, `LegacyDespawnData`, `MobDespawnHooks`, `DespawnState`; `mixin/*` | Pick-up persistence, despawn drops, spawner/trial-spawner rules, endermen, Let Me Despawn conversion |
| Tree felling | `world/trees/TreeScan` (pure), `TreePart`, `TreeBlocks`, `TreeFeller`, `LeafDecayScheduler`, `TreeFellingCommand` | One BFS scan per break, felling through break events, scheduled leaf checks, per-player toggle |
| Day length | `world/time/DaySpeedPolicy` (pure), `DayClock` | Boundary-split step; NeoForge day-time rate; weather pacing |
| Flat bedrock | `world/bedrock/FlatBedrockPolicy`, `mixin/VerticalGradientConditionMixin` | Anchor replacement where the surface condition is built |
| Triggers | `doors/ManualDoorHandler`, `RedstoneDoorHandler`, `RedstoneTransitionTracker`, `doors/mixin/*` | Hand, villager and redstone entry points; level-scoped redstone transitions |

## Dependency direction

`mixin` -> trigger handlers -> `DoorPropagationService` -> classifier / graph / mutation -> `config`.
`DoorGraphPolicy`, `DoorOperationGuard`, `RedstoneTransitionTracker`, `ForcedFuelPolicy`,
`PickupReceiptPolicy`, `FoodSnapshot`, `AttributeLimit`, `PetRules`, `OrbValues`, `DespawnRules`, `TreeScan` and
`DaySpeedPolicy` import no world state and are unit-tested directly. Entity and world features depend on
`config` only; none depends on another feature. Payload
handlers -> `integration/ClientSinks` -> sinks registered by client mods (no compile dependency).
