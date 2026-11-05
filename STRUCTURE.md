# STRUCTURE - Evil Eye Tweaks

<!-- Last full review: never -->

Code map. Behaviour: [FEATURES.md](FEATURES.md). Design: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Layout

- `src/main/java/io/github/dirtyredz/evileyetweaks/` — mod bootstrap (`EvilEyeTweaks.java`): registration only
- `src/main/java/io/github/dirtyredz/evileyetweaks/config/` — the common config spec and immutable settings snapshots
- `src/main/java/io/github/dirtyredz/evileyetweaks/inventory/` — grouping parent for menu and inventory features; no code of its own
- `src/main/java/io/github/dirtyredz/evileyetweaks/inventory/furnace/` — forced-fuel policy and its menu adapter
- `src/main/java/io/github/dirtyredz/evileyetweaks/inventory/furnace/mixin/` — furnace mixin package; nothing else may live here
- `src/main/java/io/github/dirtyredz/evileyetweaks/inventory/cosmeticarmor/` — owned cosmetic armour (0.7.0): persistent-data schema, live per-player container, slot rule, death/clone lifecycle, optional sync payload, import of a migrated document
- `src/main/java/io/github/dirtyredz/evileyetweaks/inventory/equipment/` — the equipment menu (0.7.0): registration and open validation, menu, index layout and transfer policy (pure), 2x2 crafting, armour slot rule, open and visibility payloads
- `src/main/java/io/github/dirtyredz/evileyetweaks/doors/` — door classification, graph policy, propagation, mutation, guards and trigger handlers
- `src/main/java/io/github/dirtyredz/evileyetweaks/doors/mixin/` — door mixin package (hand, villager seams, trapdoor accessor); nothing else may live here
- `src/main/java/io/github/dirtyredz/evileyetweaks/pickup/` — pick-up receipt policy, producer and payload
- `src/main/java/io/github/dirtyredz/evileyetweaks/food/` — food snapshot value, producer and payload
- `src/main/java/io/github/dirtyredz/evileyetweaks/entity/` — entity rules (0.4.0), one package each: `attributes/` (startup limits), `pets/` (ownership, teleport search, travel, injured, shoulder), `experience/` (orb clumps, Clumps conversion), `despawn/` (rules, per-mob record, Let Me Despawn conversion)
- `src/main/java/io/github/dirtyredz/evileyetweaks/entity/*/mixin/` — each entity feature's mixin package; nothing else may live there
- `src/main/java/io/github/dirtyredz/evileyetweaks/entity/slowfall/` — Slow Falling threshold (policy, fall-damage listener); its `mixin/` subpackage holds the LivingEntity wraps only
- `src/main/java/io/github/dirtyredz/evileyetweaks/world/` — world rules (0.4.0): `trees/` (scan, felling, leaf decay, toggle command), `time/` (day speed), `bedrock/` (flat bedrock policy)
- `src/main/java/io/github/dirtyredz/evileyetweaks/world/bedrock/mixin/` — the surface-rule mixin; nothing else may live here
- `src/main/java/io/github/dirtyredz/evileyetweaks/network/` — payload protocol registration
- `src/main/java/io/github/dirtyredz/evileyetweaks/integration/` — inter-mod message router and client sinks (`InterModMessages`, `ClientSinks`)
- `src/main/java/io/github/dirtyredz/evileyetweaks/integration/client/` — client-only equipment bridge: screen factory in, description/open/visibility callbacks out to Evil Eye Client
- `src/main/java/io/github/dirtyredz/evileyetweaks/integration/curios/` — loader-gated Curios equipment menu and real `CurioSlot` placement; `CuriosEquipmentIntegration` names no Curios type
- `src/main/java/io/github/dirtyredz/evileyetweaks/integration/migration/` — hand-off of cosmetic armour imports from Evil Eye World Migration
- `src/main/resources/` — `META-INF/neoforge.mods.toml`, one mixin config per feature, the `fuelgoeshere:forced_fuels` tag, lang
- `src/test/java/io/github/dirtyredz/evileyetweaks/` — pure JUnit tests (`inventory/`, `doors/`, `pickup/`, `food/`, `entity/`, `world/`)
- `src/gameTest/java/io/github/dirtyredz/evileyetweaks/` — NeoForge GameTests (`GameTestFixtures` at the root, `inventory/`, `doors/`, `pickup/`, `food/`, `entity/`, `world/`); never in the release jar
- `src/curiosGameTest/` — opt-in Curios contract GameTests and test slot types (`./gradlew -PcuriosContractTests runGameTestServer`); not part of the default fast gate, never in the release jar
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
| Protocol and hand-off | `network/TweaksNetwork`, `integration/InterModMessages`, `integration/ClientSinks` | Optional payload registration; inter-mod routing and sinks for client mods |
| Cosmetic armour | `inventory/cosmeticarmor/CosmeticArmorData` (schema), `CosmeticArmorInventory`, `CosmeticArmorSlot`, `CosmeticArmorLifecycle`, `CosmeticArmorSync`, `CosmeticArmorSnapshotPayload`, `CosmeticArmorImport` | Owned persistent data, live container, death and clone rules, sync to negotiated clients, strict import |
| Equipment menu | `inventory/equipment/EquipmentMenus`, `EquipmentMenu`, `EquipmentSessionState` (pure), `EquipmentMenuData`, `EquipmentSlotLayout`, `EquipmentTransferPolicy` (pure), `EquipmentCrafting`, `EquipmentArmorSlot`, `EquipmentOpenPayload`, `EquipmentVisibilityPayload` | One server menu: armour, cosmetic armour, inventory, 2x2 grid and curios; opening, indices, quick-move, visibility requests |
| Curios equipment | `integration/curios/CuriosEquipmentIntegration`, `CuriosEquipmentMenu`, `CuriosEquipmentSlots` | Curios's real slots in the menu, topology fingerprint, creative clone rule |
| Client and migration bridges | `integration/client/EquipmentClientBridge`, `integration/migration/CosmeticArmorImportBridge` | Equipment screen/description/open/visibility callbacks; import callback to World Migration |

| Attribute limits | `entity/attributes/AttributeLimit`, `AttributeLimits`, `mixin/RangedAttributeAccessor` | Pure entry parser; one-shot application at common setup |
| Pets | `entity/pets/PetRules` (pure), `PetOwnership`, `PetTeleportSearch`, `PetIndex`, `PetTravel`, `ChunkUnloadRescue`, `InjuredPets`, `ShoulderPets`, `Pets`; duck interfaces `TamablePet`, `PetTargetGoal`; `mixin/*` | Companion rules: follow eligibility, bounded landing search, per-level owned-mob index, portal/respawn travel, injured and shoulder rules |
| Orb clumps | `entity/experience/OrbValues` (pure), `OrbPickup`, `LegacyClumpsOrbData`, `ClumpedOrb`, `mixin/ExperienceOrbMixin` | Value-to-count clumps, one-touch payout with Mending, Clumps save conversion |
| Despawn | `entity/despawn/DespawnRules` (pure), `DespawnRecord`, `LegacyDespawnData`, `MobDespawnHooks`, `DespawnState`; `mixin/*` | Pick-up persistence, despawn drops, spawner/trial-spawner rules, endermen, Let Me Despawn conversion |
| Slow Falling | `entity/slowfall/SlowFallPolicy` (pure), `SlowFalling`, `mixin/LivingEntityMixin`; `config/MovementSettings` | Float only past the configured drop; keep fall damage cancelled |
| Tree felling | `world/trees/TreeScan` (pure), `TreePart`, `TreeBlocks`, `TreeFeller`, `LeafDecayScheduler`, `TreeFellingCommand` | One BFS scan per break, felling through break events, scheduled leaf checks, per-player toggle |
| Day length | `world/time/DaySpeedPolicy` (pure), `DayClock` | Boundary-split step; NeoForge day-time rate; weather pacing |
| Flat bedrock | `world/bedrock/FlatBedrockPolicy`, `mixin/VerticalGradientConditionMixin` | Anchor replacement where the surface condition is built |
| Triggers | `doors/ManualDoorHandler`, `RedstoneDoorHandler`, `RedstoneTransitionTracker`, `doors/mixin/*` | Hand, villager and redstone entry points; level-scoped redstone transitions |

## Dependency direction

`mixin` -> trigger handlers -> `DoorPropagationService` -> classifier / graph / mutation -> `config`.
`DoorGraphPolicy`, `DoorOperationGuard`, `RedstoneTransitionTracker`, `ForcedFuelPolicy`,
`PickupReceiptPolicy`, `FoodSnapshot`, `AttributeLimit`, `PetRules`, `OrbValues`, `DespawnRules`, `TreeScan` and
`DaySpeedPolicy`, `SlowFallPolicy`, `EquipmentSlotLayout` and `EquipmentTransferPolicy` import no world state and are unit-tested directly. Entity and world features depend on
`config` only; none depends on another feature except that the equipment menu embeds the cosmetic armour container and (behind the Curios gate) `integration/curios` extends the menu. Payload
handlers -> `integration/ClientSinks` -> sinks registered by client mods (no compile dependency).

## Inventory planners

- `inventory/actions/InventoryPlan` holds immutable slot/key/count facts shared by the pure planners.
- `inventory/sorting/SortPlanner` validates source permutations and merge/pack capacity before returning a complete plan.
- `inventory/transfer/MoveAllPlanner` plans directional moves, preserving leftovers and protected slots.
- `inventory/refill/RefillPolicy` selects exact consumed stacks and identical-first, same-kind tool spares.
- Corresponding JUnit tests live under `src/test/java/.../inventory/`.

## Inventory runtime subset (0.8.0)

- `inventory/actions/PlainStorageMenu`, `MenuDenyPolicy`, `InventoryStackKey`: conservative vanilla classification, pure exclusions and copied stack identity; `actions/mixin/CompoundContainerAccess` inspects double-chest backing identities.
- `inventory/transfer/MenuTransfers`, `TransferRequestPayload`, `TransferStatePayload`: single-use snapshots, preflight/commit and feature-v1 transport over MoveAllPlanner.
- `inventory/refill/AutoRefill`, `RefillStacks`, `RefillPreferencesPayload`: native provenance, transient state, copied tool facts, post-tick writes and feature-v1 opt-in.
- `integration/client/TransferClientBridge`, `RefillClientBridge`: physical-client-only IMC callbacks, payload delivery and lifecycle cleanup.
- `src/gameTest/.../inventory/transfer/MenuTransfersGameTests`, `refill/AutoRefillGameTests`: live vanilla menus, conservation, stale/replay/alias rejection, native food/placement and same-kind swaps.

## Inventory actions (0.8.1)

inventory/actions/StorageAccess owns inspected storage capacities and commit semantics; PlainStorageMenu classifies vanilla storage and the 27-slot player region. inventory/sorting/ supplies SortPlanner and bounded sort-v1 request/state codecs; inventory/transfer/MenuTransfers owns the shared single-use snapshots and atomic commit. integration/dank/DankInventoryAccess owns Dank bulk storage. src/inventoryGameTest/ adds opt-in live Dank tests via -PinventoryContractTests, using the cached hosted CurseMaven dependency.


## Settings service (0.9.0)

`settings/catalog/` owns allowlisted registered specs and schema/value projection; `settings/server/` owns host/op policy, per-config revisions and validated commits; `settings/network/` owns bounded typed chunks on optional settings-1; `settings/SettingsRegistration` owns lifecycle/thread dispatch. `integration/essentials/` accepts the provider; `integration/settings/` owns physical-client IMC and response delivery. `config/RemoteGameplaySettings` holds the connection projection; `EffectiveTweaksSettings` selects it only on the logical client.

## Stable feedback (0.10.0)

`integration/InterModMessages` is the sole incoming lifecycle consumer; settings adapters accept already
received values. SettingsRegistration retains registry ownership. `inventory/actions/StorageTopology`
owns pure physical topology and the shared 108-index limit. `integration/ironchests/IronChestsBacking`
recognizes exact ordinary/trapped physical backing names behind the loader gate; Dirt is excluded.

## Matching transfers (0.11.0)

- `inventory/transfer/TransferMode` selects ALL or MATCHING in MoveAllPlanner and MenuTransfers.
- `TransferRequestV2Payload` carries the mode on the additional optional version-2 channel; the v1 request/state remain compatible.
- Planner and codec JUnit tests plus MenuTransfersGameTests cover both modes and directions.
