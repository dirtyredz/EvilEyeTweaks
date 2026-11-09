# STRUCTURE - Evil Eye Tweaks

<!-- Last full review: never -->

Code map. Behaviour: [FEATURES.md](FEATURES.md). Design: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

`inventory/recipefill/RecipeFillAssembly` owns required-cell validation before planner input construction; its Assembly-level regression lives in `src/test/.../inventory/recipefill/RecipeFillAssemblyTest.java`.

## Layout

- `src/main/java/io/github/dirtyredz/evileyetweaks/` — mod bootstrap (`EvilEyeTweaks.java`): registration only
- `src/main/java/io/github/dirtyredz/evileyetweaks/config/` — the common config composer (`TweaksConfig`) and one immutable `*Settings` record per feature, each with its own nested `Spec` for its toml section
- `src/main/java/io/github/dirtyredz/evileyetweaks/inventory/` — grouping parent for menu and inventory features; no code of its own
- `src/main/java/io/github/dirtyredz/evileyetweaks/inventory/furnace/` — forced-fuel policy and its menu adapter
- `src/main/java/io/github/dirtyredz/evileyetweaks/inventory/furnace/mixin/` — furnace mixin package; nothing else may live here
- `src/main/java/io/github/dirtyredz/evileyetweaks/inventory/cosmeticarmor/` — owned cosmetic armour (0.7.0): persistent-data schema, live per-player container, slot rule, death/clone lifecycle, optional sync payload, import of a migrated document
- `src/main/java/io/github/dirtyredz/evileyetweaks/inventory/equipment/` — the equipment menu (0.7.0): registration and open validation, menu, 2x2 crafting, armour slot rule, open and visibility payloads; seven files (incl. `EquipmentMenuHandoff`, cursor ownership) plus `policy/`, `storage/` and `switching/` (ten entries)
- `src/main/java/io/github/dirtyredz/evileyetweaks/inventory/equipment/policy/` — the equipment menu's pure rules, unit-tested directly: `EquipmentSlotLayout` (index layout), `EquipmentTransferPolicy` (quick-move), `EquipmentSessionState` (stale-session state), `EquipmentMenuData` (opening data)
- `src/main/java/io/github/dirtyredz/evileyetweaks/inventory/equipment/storage/` — embedded storage tabs core (0.12.0): the `equipment_storage` menu type and opening header (`EquipmentStorageMenus`), `StorageKind`, `StorageRules` (the port: adapters register per kind; `nestable`, `prepare`, client menu factory), `StorageSource` (location-bound), `EnderStorageMenu`, `TrashStorageMenu` (0.13.0, disposal tab), `SourceLockedSlot`, pure `StorageTransferPolicy` and `StorageSelectionPolicy`; names no storage-mod type and imports nothing from `integration/storage`
- `src/main/java/io/github/dirtyredz/evileyetweaks/inventory/equipment/switching/` — the panel-switch protocol: `EquipmentStorageTransitions` (fresh-menu switches), the optional `equipment_storage` v1 request/state payloads and the `equipment_trash` v1 request (`EquipmentTrashRequestPayload`, 0.13.0)
- `src/main/java/io/github/dirtyredz/evileyetweaks/inventory/actions/` — shared inventory-action core: immutable planner facts, stack identity, storage classification and topology, deny policy, the per-player snapshot session store (`SnapshotSession`, `SnapshotSessions`) that transfer and sort both claim from, and `SnapshotLifecycle` (revocation events shared with the recipe fill's sessions); `StorageAccessProvider` (0.13.0: a menu classifies itself) and `PlainStorageMenu.mainOnly`; depends on no feature
- `src/main/java/io/github/dirtyredz/evileyetweaks/inventory/actions/mixin/` — the double-chest backing accessor; nothing else may live here
- `src/main/java/io/github/dirtyredz/evileyetweaks/inventory/sorting/` — sort planner, `MenuSorting` (claim and commit), sort-v1 request/state payloads
- `src/main/java/io/github/dirtyredz/evileyetweaks/inventory/transfer/` — move-all planner, `TransferMode`, `MenuTransfers` (claim and commit), transfer-v1/v2 request and v1 state payloads
- `src/main/java/io/github/dirtyredz/evileyetweaks/inventory/recipefill/` — recipe fill (0.14.0): `RecipeFillService` (server claim, plan, check, commit), `RecipeFillAssembly` (slots to planner facts and back, shared with the client preview), `RecipeFillOutcome`; subpackages below
- `src/main/java/io/github/dirtyredz/evileyetweaks/inventory/recipefill/planning/` — pure planner: `RecipeFillFacts`, `RecipeFillPlan`, `RecipeFillPlanner`, plus `CraftingRecipeLayout` (shaped/shapeless recipe cells per grid size)
- `src/main/java/io/github/dirtyredz/evileyetweaks/inventory/recipefill/menu/` — `CraftingMenuAccess` (the three supported grids, both sides), `CraftingTableMenus` (the generic class-name registry of CraftingMenu subclasses; `integration/ArsNouveauIntegration` registers Ars craft when loaded)
- `src/main/java/io/github/dirtyredz/evileyetweaks/inventory/recipefill/source/` — the carried-storage port: `CarriedIngredientSource`, `CarriedIngredientSources` (provider registry)
- `src/main/java/io/github/dirtyredz/evileyetweaks/inventory/recipefill/session/` — `RecipeFillSessions` (own token domain, availability publisher), `RecipeFillCommit` (preflight and write)
- `src/main/java/io/github/dirtyredz/evileyetweaks/inventory/recipefill/network/` — `recipe_fill` v1 payloads: request, state, result
- `src/main/java/io/github/dirtyredz/evileyetweaks/inventory/refill/` — auto refill policy, runtime state, copied stack facts, opt-in preferences payload
- `src/main/java/io/github/dirtyredz/evileyetweaks/doors/` — door classification, graph policy, propagation, mutation, guards and trigger handlers
- `src/main/java/io/github/dirtyredz/evileyetweaks/doors/mixin/` — door mixin package (hand, villager seams, trapdoor accessor); nothing else may live here
- `src/main/java/io/github/dirtyredz/evileyetweaks/pickup/` — pick-up receipt policy, producer and payload
- `src/main/java/io/github/dirtyredz/evileyetweaks/food/` — food snapshot value, producer and payload
- `src/main/java/io/github/dirtyredz/evileyetweaks/entity/` — entity rules (0.4.0), one package each: `attributes/` (startup limits), `pets/` (ownership, teleport search, travel, injured, shoulder), `experience/` (orb clumps, Clumps conversion), `despawn/` (rules, per-mob record, Let Me Despawn conversion)
- `src/main/java/io/github/dirtyredz/evileyetweaks/entity/*/mixin/` — each entity feature's mixin package; nothing else may live there
- `src/main/java/io/github/dirtyredz/evileyetweaks/entity/slowfall/` — Slow Falling threshold (policy, fall-damage listener); its `mixin/` subpackage holds the LivingEntity wraps only
- `src/main/java/io/github/dirtyredz/evileyetweaks/world/` — world rules (0.4.0): `trees/` (scan, felling, leaf decay, toggle command), `time/` (day speed), `bedrock/` (flat bedrock policy)
- `src/main/java/io/github/dirtyredz/evileyetweaks/world/bedrock/mixin/` — the surface-rule mixin; nothing else may live here
- `src/main/java/io/github/dirtyredz/evileyetweaks/settings/` — settings-service lifecycle wiring (`SettingsRegistration`: listeners and registry ownership only)
- `src/main/java/io/github/dirtyredz/evileyetweaks/settings/catalog/` — allowlisted registered specs, schema/value projection, authored metadata and the activation-text policy
- `src/main/java/io/github/dirtyredz/evileyetweaks/settings/network/` — optional settings-1 payloads, wire format and bounded chunking
- `src/main/java/io/github/dirtyredz/evileyetweaks/settings/server/` — host/op policy, per-config revisions and commits (`SettingsService`), per-connection state (`SettingsConnections`), request reassembly (`SettingsRequests`) and the tick publisher (`SettingsPublisher`)
- `src/main/java/io/github/dirtyredz/evileyetweaks/network/` — payload registration only (`TweaksNetwork`); payload types live with their feature
- `src/main/java/io/github/dirtyredz/evileyetweaks/integration/` — inter-mod message router and client sinks (`InterModMessages`, `ClientSinks`), plus one-class loader gates that only register into a core registry (`ArsNouveauIntegration`); every other other-mod or client-mod seam lives in one of the eight subfolders (`client`, `curios`, `dank`, `essentials`, `ironchests`, `migration`, `settings`, `storage`)
- `src/main/java/io/github/dirtyredz/evileyetweaks/integration/client/` — client-only bridges to Evil Eye Client: equipment, equipment storage (`EquipmentStorageClientBridge`), transfer, sort, refill and recipe fill callbacks (`RecipeFillClientBridge`, `RecipeFillPreview`), and the shared `SnapshotTicket` holder (sort/transfer only)
- `src/main/java/io/github/dirtyredz/evileyetweaks/integration/curios/` — loader-gated Curios equipment menu and real `CurioSlot` placement; `CuriosEquipmentIntegration` names no Curios type
- `src/main/java/io/github/dirtyredz/evileyetweaks/integration/storage/` — loader gate for storage-mod adapters (`StorageIntegrations`: registers each loaded mod's adapter into the core's `StorageRules`; `available`, `prepare`, `open` delegate to it). Depends on `inventory/equipment`; the core never imports this package
- `src/main/java/io/github/dirtyredz/evileyetweaks/integration/storage/sophisticated/` — Sophisticated Backpacks discovery (`BackpackDiscovery`, read-only selection) and opening (`BackpackStorageAdapter`), `CarriedBackpackSource` (0.14.0, recipe fill source), `EmbeddedBackpackMenu` (native `BackpackContainer` under the storage menu type) and `BackpackSettingsReturn` (settings round trip) and `BackpackStorageAccess` (0.13.0: sort/transfer classification of the embedded backpack, native sort); every Sophisticated type stays here
- `src/main/java/io/github/dirtyredz/evileyetweaks/integration/storage/enderchests/` — EnderChests Pouch and Bag selection and binding (`EnderSourceResolver`), the tab opening (`EnderStorageAdapter`) and `CarriedPouchSource` (0.14.0, recipe fill source, Pouch only); every EnderChests/ShetiPhian type stays here
- `src/main/java/io/github/dirtyredz/evileyetweaks/integration/dank/` — loader-gated Dank Storage bulk-storage access
- `src/main/java/io/github/dirtyredz/evileyetweaks/integration/dank/remote/` — remote Dank view (0.14.2): `DankContentsProducer` (server, sends carried Dank contents on change) and `DankRemoteView` (loader gate, capability provider) name Dank types; `DankContentsPayload`, `RemoteDankContents` (client store), `RemoteDankHandler` (read-only IItemHandler) and `RemoteDankLifecycle` do not
- `src/main/java/io/github/dirtyredz/evileyetweaks/integration/essentials/` — accepts the Evil Eye Essentials settings provider; `TrashCanAdapter` (0.13.0) authorises the panel trash from Essentials' live `/trashcan` node
- `src/main/java/io/github/dirtyredz/evileyetweaks/integration/ironchests/` — loader-gated Iron Chests physical backing recognition
- `src/main/java/io/github/dirtyredz/evileyetweaks/integration/migration/` — hand-off of cosmetic armour imports from Evil Eye World Migration
- `src/main/java/io/github/dirtyredz/evileyetweaks/integration/settings/` — physical-client settings IMC bridge and response delivery (`SettingsClientBridge`)
- `src/main/resources/` — `META-INF/neoforge.mods.toml`, `assets/evileye_tweaks/settings/metadata.json` (settings presentation facts), lang, the `fuelgoeshere:forced_fuels` tag, and one mixin config per feature at the root (an intentionally flat set: Mixin resolves configs by file name)
- `src/test/java/io/github/dirtyredz/evileyetweaks/` — pure JUnit tests, mirroring the main packages (`config/`, `doors/`, `entity/`, `food/`, `integration/`, `inventory/`, `pickup/`, `settings/`, `world/`)
- `src/gameTest/java/io/github/dirtyredz/evileyetweaks/` — NeoForge GameTests (`GameTestFixtures` at the root, then `doors/`, `entity/`, `food/`, `integration/`, `inventory/`, `pickup/`, `settings/`, `world/`); never in the release jar
- `src/curiosGameTest/` — opt-in Curios contract GameTests and test slot types (`./gradlew -PcuriosContractTests runGameTestServer`); not part of the default fast gate, never in the release jar
- `src/storageGameTest/` — opt-in storage contract GameTests (`./gradlew -PstorageContractTests runGameTestServer`, Sophisticated Core/Backpacks from Modrinth Maven on the runtime classpath); never in the release jar
- `src/wornStorageGameTest/` — opt-in worn-storage GameTests needing both Curios and storage mods (`./gradlew -PstorageContractTests -PcuriosContractTests runGameTestServer`); gated on both flags, not part of the default fast gate, never in the release jar
- `src/inventoryGameTest/` — opt-in live Dank Storage GameTests (`./gradlew -PinventoryContractTests runGameTestServer`, cached hosted CurseMaven dependency); not part of the default fast gate, never in the release jar
- `src/gameTest/resources/` — GameTest structures (`empty`, `plot`) and test-only coal cooking recipes
- `docs/` — architecture, decisions, gotchas, upstream contracts, release notes
- `.github/`, `.ci/`, `gradle/`, `gradlew*`, `.gitattributes`, `.gitignore`, `tools/test-world/datapack/` — synced workspace tooling; edit `tools/mod-template/` in the workspace and sync

## Components
| Component | Files | Responsibility |
|---|---|---|
| Bootstrap | `EvilEyeTweaks` | Register config and event listeners; no feature logic |
| Config | `config/TweaksConfig`, `InventoryActionSettings`, one `*Settings` record per feature | Composes the nested `Spec`s in toml order and reloads them into immutable snapshots; test override hooks used only by GameTest batches |
| Fuel policy | `inventory/furnace/ForcedFuelPolicy` | Pure routing decision table |
| Fuel adapter | `inventory/furnace/FurnaceRoutingHooks`, `mixin/AbstractFurnaceMenuMixin` | Wrap only the `canSmelt` call inside `quickMoveStack`; never move items |
| Door model | `doors/DoorCategory`, `DoorDescriptor`, `DoorClassifier` | Supported classes, settings filter, blacklist, upper-half normalization, hand-openable check |
| Door graph | `doors/DoorGraphPolicy` | Pure neighbourhoods, strict radius, iterative traversal |
| Propagation | `doors/DoorPropagationService`, `DoorMutationAdapter`, `DoorOperationGuard` | Loaded-world reads, per-family mutation, per-level re-entry guard |
| Pick-up receipts | `pickup/PickupReceiptPolicy`, `PickupReceiptProducer`, `PickupReceiptPayload` | Pure absorbed-amount rule; Pre-event bracket; optional payload |
| Food snapshots | `food/FoodSnapshot`, `FoodSnapshotProducer`, `FoodSnapshotPayload` | Change test; per-player last-sent; optional payload |
| Protocol and hand-off | `network/TweaksNetwork`, `integration/InterModMessages`, `integration/ClientSinks` | Optional payload registration (payload types live with their feature); inter-mod routing and sinks for client mods |
| Cosmetic armour | `inventory/cosmeticarmor/CosmeticArmorData` (schema), `CosmeticArmorInventory`, `CosmeticArmorSlot`, `CosmeticArmorLifecycle`, `CosmeticArmorSync`, `CosmeticArmorSnapshotPayload`, `CosmeticArmorImport` | Owned persistent data, live container, death and clone rules, sync to negotiated clients, strict import |
| Equipment menu | `inventory/equipment/EquipmentMenus`, `EquipmentMenu`, `policy/EquipmentSessionState` (pure), `policy/EquipmentMenuData`, `policy/EquipmentSlotLayout`, `policy/EquipmentTransferPolicy` (pure), `EquipmentCrafting`, `EquipmentArmorSlot`, `EquipmentOpenPayload`, `EquipmentVisibilityPayload` | One server menu: armour, cosmetic armour, inventory, 2x2 grid and curios; opening, indices, quick-move, visibility requests |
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
| Snapshot sessions | `inventory/actions/SnapshotSession`, `SnapshotSessions` | One server-owned snapshot per player menu: token, full-menu copy, lifecycle revocation (open, close, dimension, clone, logout), `claim` (consume-once, then re-validate), shared planner facts and all-or-nothing commit; features register a `Publisher` for their state payload |
| Storage classification | `inventory/actions/PlainStorageMenu`, `StorageAccess`, `StorageAccessProvider`, `StorageTopology`, `MenuDenyPolicy`, `InventoryStackKey`, `mixin/CompoundContainerAccess` | Conservative vanilla classification by physical topology, the shared 108-index limit, pure exclusions, copied stack identity; double-chest backing identities; unknown subclasses fail closed; menus implementing `StorageAccessProvider` (equipment, trash, Ender, embedded backpack) classify themselves, asked first, deny list still applied; `mainOnly` = 27 main slots only |
| Planners | `inventory/actions/InventoryPlan`, `inventory/sorting/SortPlanner`, `inventory/transfer/MoveAllPlanner`, `inventory/refill/RefillPolicy` (all pure) | Immutable slot/key/count facts; permutation validation and packing; directional moves preserving leftovers and protected slots; exact consumed stacks and same-kind tool spares |
| Sorting | `inventory/sorting/MenuSorting`, `SortRequestPayload`, `SortStatePayload` | Sort-v1 (bounded, at most 108 source indices): claim a session, plan with `SortPlanner`, commit; publishes group indices to negotiated clients |
| Transfer | `inventory/transfer/MenuTransfers`, `TransferMode`, `TransferRequestPayload` (v1), `TransferRequestV2Payload`, `TransferStatePayload` | Move-all (0.8.0) and matching-only (0.11.0) transfers over a claimed session; v1 request always runs ALL, v2 adds the mode on its own optional channel |
| Refill | `inventory/refill/AutoRefill`, `RefillStacks`, `RefillPreferencesPayload` | Native provenance, transient per-player state, copied tool facts, post-tick writes, refill-v1 opt-in |
| Equipment hand-off | `inventory/equipment/EquipmentMenuHandoff` | Moves the cursor of any open menu onto the menu that opened (else back to the inventory); `seamless` providers skip the client-side close so tab switches keep the screen |
| Storage tabs | `inventory/equipment/storage/*`, `switching/*` | `equipment_storage` menu type and opening header, the `StorageRules` port, location-bound `StorageSource`, `EnderStorageMenu`, `TrashStorageMenu` (36 disposal slots, destroyed on leave), pure transfer/selection policies; `switching/` holds the fresh-menu transitions, the negotiated v1 request/state payloads and the trash-v1 request |
| Storage adapters | `integration/storage/StorageIntegrations`, `sophisticated/*` (incl. `BackpackStorageAccess`), `enderchests/EnderStorageAdapter` | The only code naming Sophisticated and EnderChests types; resolve the source, build the embedded menu, answer `nestable`; registered into `StorageRules` at startup |
| Storage client bridge | `integration/client/EquipmentStorageClientBridge` | Physical-client IMC: storage screen factory, description, request and availability callbacks; refused-target sink in `ClientSinks` |
| Dank storage | `integration/dank/DankInventoryAccess` | Explicit Dank bulk-storage adapter behind the loader gate (one `setItemsDank`, ghost slots and auto-sort preserved) |
| Iron Chests | `integration/ironchests/IronChestsBacking` | Exact ordinary/trapped physical backing names behind the loader gate; Dirt excluded |
| Settings service | `settings/SettingsRegistration` (wiring, registry), `settings/catalog/*`, `settings/server/*`, `settings/network/*`, `config/RemoteGameplaySettings`, `EffectiveTweaksSettings` | Allowlisted registered specs, schema/value projection, host/op policy, per-config revisions, validated commits, per-connection state and publisher, bounded typed chunks on optional settings-1; the connection projection is selected only on the logical client |
| Settings adapters | `integration/essentials/EssentialsSettingsProvider`, `TrashCanAdapter`, `integration/settings/SettingsClientBridge` | Accept the Essentials provider; `TrashCanAdapter` registers TRASH into `StorageRules` when Essentials is loaded (live `/trashcan` node + `canUse`); physical-client IMC and response delivery |
| Inter-mod routing | `integration/InterModMessages` | Sole incoming IMC lifecycle consumer; adapters accept already-received values |
| Recipe fill | `inventory/recipefill/*`, `integration/client/RecipeFillClientBridge`, `RecipeFillPreview`, `integration/storage/*/Carried*Source`, `integration/ArsNouveauIntegration` (registers Ars's craft-glyph menu into `menu/CraftingTableMenus`) | Grid + inventory + carried backpack + Ender Pouch fill: pure complete planner, own token domain, optional `recipe_fill` v1, withdrawal-only sources behind loader gates, all-or-nothing commit |
| Client inventory bridges | `integration/client/TransferClientBridge`, `SortClientBridge`, `RefillClientBridge`, `SnapshotTicket` | Physical-client-only IMC callbacks and lifecycle cleanup; `SnapshotTicket` holds the menu/token/connection of one server snapshot and spends all tickets together |

## Dependency direction

`mixin` -> trigger handlers -> `DoorPropagationService` -> classifier / graph / mutation -> `config`.
`DoorGraphPolicy`, `DoorOperationGuard`, `RedstoneTransitionTracker`, `ForcedFuelPolicy`,
`PickupReceiptPolicy`, `FoodSnapshot`, `AttributeLimit`, `PetRules`, `OrbValues`, `DespawnRules`, `TreeScan` and
`DaySpeedPolicy`, `SlowFallPolicy`, `EquipmentSlotLayout`, `EquipmentTransferPolicy` (both in `equipment/policy`), `StorageTransferPolicy` and `StorageSelectionPolicy` import no world state and are unit-tested directly. Entity and world features depend on
`config` only; none depends on another feature except that the equipment menu embeds the cosmetic armour container and (behind the Curios gate) `integration/curios` extends the menu. The dependency runs one way: `integration/storage` and `integration/essentials` depend on `inventory/equipment/storage` (the core owns the `StorageRules` port and `StorageKind`; `StorageIntegrations.register()` registers the adapters into it), and the core imports nothing from `integration/storage`. Inside `inventory/equipment`, `switching/` depends on `storage/` (transitions open storage menus) but not the reverse: `storage/` hands the cursor over through the top-level `EquipmentMenuHandoff`. `policy/` is a leaf. The `inventory/equipment` menus implement `inventory/actions/StorageAccessProvider` (features depend on the actions core, never the reverse). Payload
handlers -> `integration/ClientSinks` -> sinks registered by client mods (no compile dependency).

`inventory/recipefill` depends on `inventory/actions` (stack keys, plan facts, lifecycle) and on `inventory/equipment` (the equipment menu is a supported grid); storage adapters register into its `source/` port, which imports nothing from them. `inventory/transfer` and `inventory/sorting` depend on `inventory/actions` (planner facts, storage classification, snapshot
sessions) and on `config`, never on each other. `inventory/actions` knows no feature: features register publishers with
`SnapshotSessions`. `integration/*` adapters depend inward on `inventory/actions`; the reverse crosses only behind a loader
gate (`StorageAccess.classify`). The client bridges share state through `SnapshotTicket`, not through each other. In
`settings/`, `SettingsRegistration` wires listeners and owns the registry; `settings/server` objects hold no listeners.

## Tests

JUnit planner, codec and settings tests mirror the main packages under `src/test/java/.../` (`inventory/`, `settings/`,
`integration/`, `config/`...). Live-menu coverage is in `src/gameTest/.../inventory/` (`transfer/MenuTransfersGameTests`,
`sorting/MenuSortingGameTests`, `actions/PlainStorageGameTests`, `refill/AutoRefillGameTests`: conservation, stale/replay/alias
rejection, native food/placement, same-kind swaps), with Dank and Curios contract runs in the opt-in source sets above.
Storage tabs: unit `StorageTransferPolicyTest`, `StorageSelectionPolicyTest`, `switching/EquipmentStorageRequestPayloadTest`; default GameTests `inventory/equipment/storage/EquipmentStorageMenuGameTests` and `switching/EquipmentStorageTransitionGameTests` (test source, `PanelTestPlayer`); opt-in `-PstorageContractTests`: `EnderStorageContractGameTests`, `BackpackSettingsReturnGameTests`, `EmbeddedBackpackGameTests`. 0.13.0: unit `EquipmentStorageRequestPayloadTest` also covers TRASH and the trash payload; default GameTests `storage/TrashStorageGameTests` and `storage/PanelStorageActionGameTests` (panel sort/move-all).

Recipe fill (0.14.0): unit `inventory/recipefill/planning/RecipeFillPlannerTest`, `network/RecipeFillPayloadTest`; default GameTests
`inventory/recipefill/RecipeFillGameTests`, `RecipeFillSessionGameTests` (incl. layouts), `CombinedRecipeFillGameTests` (test sources on the real
port); opt-in `-PstorageContractTests`: `integration/storage/CarriedStorageFillGameTests`.
