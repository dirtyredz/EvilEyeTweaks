# Architecture

## Shape

One mod, independent feature packages. Each feature owns a pure policy, a thin adapter to the game,
and its own mixin package and mixin config. Features share only the config snapshot holder and, for the inventory
actions, `inventory/actions` (planner facts, storage classification and the snapshot session store, which knows no
feature: transfer and sort each register a publisher with it and never call each other). There is no central tick
handler.

## Side and data boundaries

- All decisions run on the logical server. The furnace policy also runs during client-side menu
  prediction (vanilla calls `quickMoveStack` on both sides), but it only answers a question; the
  menu's server result is authoritative and no client-side transaction exists.
- Door propagation runs only for `ServerLevel`s.
- One registry entry (0.7.0): the `evileye_tweaks:equipment` menu type (a `DeferredRegister`). Saved data is the owned
  player document `evileye_tweaks:cosmetic_armor_v1` in the player's persistent data (below) plus entity NBT keys (0.4.0): `evileye_tweaks:orb_values` on
  experience orbs and `evileye_tweaks:despawn` on mobs that picked something up or came from a spawner;
  NeoForge itself saves the day-time rate in level.dat. Removing the mod drops the entity keys (a clump then loads
  as one vanilla orb of its total, which vanilla saves as a short) and leaves the last day rate set.
- One command: `/treefelling toggle` (any player; toggles a player tag).
- Optional payloads, each group registered `optional()` and sent only to connections that negotiated it. Protocol "2"
  (`TweaksNetwork.PROTOCOL_VERSION`): server-to-client `pickup_receipt` and `food_snapshot` (0.3.0) and `cosmetic_armor`
  (0.7.0); client-to-server `equipment_open` and `equipment_visibility` (0.7.0). Separately versioned groups: `inventory_transfer`
  v1 (state, request), `inventory_transfer_v2` v2 (mode request), `inventory_sort` v2 (state, request), `inventory_refill`
  v1 (preferences) and `settings-1` (below). Vanilla clients connect normally. The exception is the menu
  registry entry: a NeoForge client without Tweaks 0.7+ can no longer join a server running it (registry sync); the
  pack ships Tweaks on both sides.
- Settings are read from immutable snapshots (`TweaksConfig.furnace()` / `doors()`), rebuilt on
  config load/reload.

## Fuel routing

`AbstractFurnaceMenu.quickMoveStack` asks `canSmelt(stack)` to decide whether a stack prefers the input
slot. The mixin wraps that one call (MixinExtras `@WrapOperation`, required count 1) and answers
"no" when `ForcedFuelPolicy` says a forced fuel should go to the fuel slot. The menu then takes its
own fuel branch. The adapter (`FurnaceRoutingHooks`) only gathers facts: is it fuel (the menu's own
`isFuel`), is it tagged, what is in slot 1. It never moves items.

## Door sync

```
hand (BlockStateBase.useWithoutItem RETURN) ─┐
villager (InteractWithDoor seams)            ├─> DoorPropagationService.propagate(level, pos, open, cause)
redstone (NeighborNotifyEvent)               ┘        │
                                                      ├─ DoorClassifier.describe(seed)      settings, class, blacklist, upper→lower
                                                      ├─ DoorOperationGuard.enter(dimension) re-entry refused per level
                                                      ├─ DoorGraphPolicy.collect(...)        pure BFS, strict radius, visited set
                                                      │     member = isLoaded && supported && same display name (cached per block)
                                                      └─ DoorMutationAdapter.apply(peer)     door setOpen / trapdoor OPEN / parallel gate OPEN+FACING
```

- The hand trigger compares the immutable pre-click state (`this`) with the world after the click, so
  only a real `OPEN` change propagates. Crouch and `canOpenByHand` are checked before propagating.
- The villager seams use the methods' own arguments: `rememberDoorToClose` (HEAD, the door is already
  open) and the single `DoorBlock.setOpen` call in `closeDoorsThatIHaveOpenedOrPassedThrough`
  (wrapped, then propagated with the same `open` value).
- The redstone trigger finds the seed next to the source, asks the level-scoped
  `RedstoneTransitionTracker` whether this is a new transition, and propagates the source's power
  state. The tracker and guard are cleared on level unload.

## Producers for Evil Eye Client (0.3.0)

```
ItemEntityPickupEvent.Pre  HIGHEST: copy stack --+  (other listeners: backpacks absorb)
                           LOWEST:  compare -----+-> PickupReceiptPolicy.absorbed -> PickupReceiptPayload --+
PlayerTickEvent.Post -> FoodSnapshot.worthSending(last, now) -> FoodSnapshotPayload ------------------------+
                                                                                                             v
                                        client: payload handler -> integration/ClientSinks -> client mod sink (IMC)
```

- Last-sent food snapshots are kept in a `WeakHashMap` keyed by the player object and removed on
  logout; a respawned player is a new object and gets fresh values.
- Per-event pick-up copies live in a `WeakHashMap` keyed by the event, removed at the lowest listener.
- GameTests capture both producers through `captureForTests` hooks instead of sending.

## Entity and world rules (0.4.0)

Every rule runs at the decision it changes; none adds a tick loop over entities or blocks.

| Rule | Seam | Work per occurrence |
|---|---|---|
| Attribute limits | `FMLCommonSetupEvent` (both sides) | once per game start |
| Day length | `LevelTickEvent.Pre` (Overworld, LOWEST) -> `ServerLevel.setDayTimePerTick` | arithmetic; the rate, and NeoForge's time sync, change only around dusk and dawn |
| Flat bedrock | `VerticalGradientConditionSource.apply` | once per surface-rule build (per chunk) |
| Orb clumps | `ExperienceOrb` merge, award, touch, save, load | vanilla's once-a-second merge scan; payout O(distinct values) once nothing is left to mend |
| Despawn | `Mob.setItemSlotAndDropWhenKilled`, `setPersistenceRequired`, the far/idle `checkDespawn` discards, `FinalizeSpawnEvent`, `EnderMan.requiresCustomPersistence`, `ArmorItem.dispenseArmor` | per mob decision; a trial spawner is looked up at its remembered position |
| Slow Falling threshold | `LivingEntity.aiStep` and `travel` (`hasEffect(SLOW_FALLING)` wrapped), `LivingFallEvent` | two comparisons per call for players only; no tick handler |
| Tree felling | `BlockEvent.BreakEvent` | one BFS scan (at most 500 blocks, each position classified once), then the felling |
| Leaf decay | `NeighborNotifyEvent` (a block became air) -> per-level schedule -> `LevelTickEvent.Post` | six neighbour reads per air change; one check per scheduled leaf |
| Pets | `PetIndex` (join/leave) feeds `PetTravel` (travel, changed-dimension, clone, respawn events); `PersistentEntitySectionManager.tick` before `processUnloads`; `TamableAnimal.teleportToAroundBlockPos`; `LivingDamageEvent.Post`; `GoalSelector.tick` and `TargetGoal.canContinueToUse`; `PlayerTickEvent.Post` for players carrying a shoulder pet | per event; a player's pets come from the per-level owned-mob index, never from every entity |

```
log broken (BreakEvent) -> TreeFeller.canFell -> TreeScan.scan(origin, TreeBlocks.classifier) -> TREE?
    -> size limit -> breakParts, furthest first: CommonHooks.fireBlockBreak, Block.playerDestroy, removeBlock
    -> hurtAndBreak(broken - 1); vanilla then breaks the clicked log
```

Conversions read the upstream save formats and write only the owned ones: `LegacyClumpsOrbData`
(`clumpedMap`) and `LegacyDespawnData` (`almanac_picked_slots`, `letmedespawn_*`).

## Cosmetic armour and the equipment menu (0.7.0)

```
player persistent data  evileye_tweaks:cosmetic_armor_v1  (CosmeticArmorData, schema v1)
        ^ written on every change             |
CosmeticArmorInventory (live Container per ServerPlayer) <- CosmeticArmorSlot (one item that canEquip there)
        |                                     |
   EquipmentMenu (0 result, 1-4 grid, 5-8 armour, 9-35 inv, 36-44 hotbar, 45 offhand, 46-49 cosmetic, 50+ curios)
        |  + CuriosEquipmentMenu / CuriosEquipmentSlots (real CurioSlot, behind the Curios loader gate)
        v
CosmeticArmorSync -> cosmetic_armor payload -> client sink (own: login/respawn/dimension/change; others: StartTracking)
```

- **Schema.** `{Version 1, Items [{Slot 0..3 = feet, legs, chest, head, ...ItemStack.save}], SkinMask 0..15, optional
  Receipt {Format, SourceHash}, optional opaque Legacy}`. Decoding is strict and never overwrites an unreadable
  document. Removing the mod leaves the document in place.
- **Lifecycle.** `LivingDropsEvent` (HIGHEST): cosmetic armour drops with the inventory unless keepInventory or
  `[cosmeticArmor] keepThroughDeath`; a vanishing curse destroys. `PlayerEvent.Clone` copies the document explicitly,
  because NeoForge copies only `PlayerPersisted`.
- **Menu.** `EquipmentMenus` registers the type and validates opening (alive, not spectator, at most 512 curio slots).
  A stack on the inventory cursor moves server-side to the new menu's cursor. The curio topology is fixed per
  session: before every click and broadcast the menu compares a fingerprint (per handler identity, stack identities,
  slot count, cosmetic and visibility flags); a mismatch, or Curios's own `resetSlots`, invalidates the session, which
  then refuses clicks and closes through `stillValid`, returning the grid and cursor; the server then reopens a fresh
  equipment menu over the new layout carrying the cursor (`EquipmentMenus.reopenAfterLayoutChange`). Pick-all (double click) only
  scans grid, inventory, hotbar and offhand.
- **Transfer.** `EquipmentTransferPolicy` (pure): inventory and hotbar shift-click goes to the matching empty armour
  slot, an empty offhand, functional curio slots, then the inventory/hotbar swap; never to cosmetic slots; everything
  else goes to the inventory.
- **Visibility.** The client sends its desired values (container id, session, skin mask, up to 512 `{id, index, render}`);
  `applyTo` validates session, container and `stillValid` before the skin mask and the Curios render flags change. The render
  flag is set only where Curios allows toggling and is synced with Curios's own `SPacketSyncRender`.
- **Client contracts.** `integration/client/EquipmentClientBridge` (client only) registers the screen through
  `RegisterMenuScreensEvent` using the factory Evil Eye Client sends (`equipment_screen_v1`), and sends back
  `equipment_menu_description_v1` (`Function<AbstractContainerMenu, CompoundTag>`), `equipment_open_v1` (`BooleanSupplier`)
  and `equipment_visibility_v1` (`Consumer<CompoundTag>`). Without a factory the menu closes at once. The display sink
  `cosmetic_armor_display_v1` (`BiConsumer<UUID, CompoundTag>`) lives in `ClientSinks`.
- **Migration hand-off.** `integration/migration/CosmeticArmorImportBridge` sends Evil Eye World Migration
  `cosmetic_armor_import_v1` (`BiFunction<ServerPlayer, CompoundTag, Boolean>`). `CosmeticArmorImport` runs on the server
  thread, accepts a complete document with a receipt only into an unused target, treats the same receipt as already
  imported, and otherwise answers CONFLICT or INVALID.
- **Curios** is a `compileOnly` optional dependency (`maven.theillusivec4.top`, 9.5.1+1.21.1); `-PcuriosContractTests`
  adds `src/curiosGameTest/` and puts Curios on that run's runtime classpath.

## Embedded storage tabs (0.12.0)

```
EquipmentStorageRequestPayload(containerId, target) -> EquipmentStorageTransitions
   target pre-resolved (StorageRules.prepare, registered by StorageIntegrations) -> EquipmentMenuHandoff (cursor) -> seamless open of a FRESH menu
   refused -> EquipmentStorageStatePayload;  failure after the old menu closed -> closeContainer
```

- **Fresh-menu transitions.** Equipment, backpack and ender are separate server menus; a switch never mutates a menu.
  The request must name the open menu's containerId and the open menu must be an `EquipmentMenu` or a storage menu.
  The target is resolved before anything closes, so refusals leave the old menu intact.
- **Dependency direction.** The core (`inventory/equipment/storage`, `switching`) owns a small port, `StorageRules`: `StorageKind`,
  the per-kind adapter (prepare an opening, build the client menu, answer `nestable`) and the `nestable` check. `integration/storage`
  depends on the core: `StorageIntegrations.register()` registers an adapter per loaded storage mod at startup. The core
  imports nothing from `integration/storage`; a kind with no adapter is simply unavailable.
- **Cursor ownership.** `EquipmentMenuHandoff` takes the cursor of any open menu and installs it on the menu that opened,
  else `placeItemBackInInventory`; it moves once. `seamless(...)` returns false from
  `shouldTriggerClientSideContainerClosingOnOpen`, so the client screen is not closed first (no mouse jump).
  `EquipmentMenus.open` uses the same hand-off.
- **Source binding.** A `StorageSource` binds location (inventory slot or `curio|<id>|<index>`), item kind, owner/code,
  backing identity and size; `valid(player)` is re-checked before every click, quick-move and broadcast, and any change
  invalidates. The source's own inventory slot is a `SourceLockedSlot` (no pick-up, no swap on its hotbar key or
  offhand 40).
- **Backpack.** `EmbeddedBackpackMenu` is Sophisticated's own `BackpackContainer` over the real context; only
  the type, validity, storage-access/kind/session/capacity, locked-slot and settings hooks are overridden (`getType`, `stillValid`,
  `storageAccess`, `openSettings`, `storageKind`, `storageSession`, `storageCapacity`, `lockedMenuSlot`), so slots, upgrades, sorting
  and sync stay native. `EmbeddedBackpackUpgradeGameTests` pins the upgrade-slot/upgrade-container contract the client's Backpack
  dock relies on (native slot ids beyond `menu.slots`, crafting container, enable state, removal while open); no server behaviour added.
  **Settings round trip:** `openSettings` flags the player; when Sophisticated reopens a plain `BackpackContainer` (settings
  close sends an empty `BackpackOpenPayload`) the next server task replaces it with the embedded menu over the same
  context, carrying the cursor. Any other menu or logout clears the flag.
- **Ender.** `EnderStorageMenu` shows `capacity` (1..54) storage slots over the LIVE backing. Pouch = the player's own
  vanilla ender inventory; Bag = shared `ChestHelper.getChest(level, owner, code)` with accessible size
  `InventoryInternal.getContainerSize()`. Selection is pouch before bag, worn before inventory, inventory last slot first.
  Nestable items (backpacks, pouches, bags) cannot enter; existing ones can be taken out.
- **Negotiation.** Independent optional registrar `equipment_storage` version 1 (equipment-v1 and global protocol "2"
  unchanged). IMC: the client bridge sends `equipment_storage_screen_v1`, `equipment_storage_description_v1`,
  `equipment_storage_request_v1` and `equipment_storage_available_v1` (factory registered and channel negotiated);
  `ClientSinks` gains `equipment_storage_status_v1`. Routed by `InterModMessages`. The menu type is a registry entry:
  server and client both need Tweaks 0.12.0.

## Panel trash and self-classifying menus (0.13.0)

```
button -> EquipmentTrashRequestPayload(containerId)   (optional channel equipment_trash v1; Client sends only if negotiated)
   -> EquipmentStorageTransitions.request(player, id, Target.TRASH) -> StorageRules (TRASH) -> TrashCanAdapter -> EquipmentStorageMenus.openTrash
   refused -> EquipmentStorageStatePayload (storage-v1; only clients that asked can receive TRASH)
```

- **Authorisation.** `TrashCanAdapter` is registered only when Essentials is loaded. TRASH is available exactly when the server's
  live command dispatcher has a `trashcan` root node and `node.canUse(player.createCommandSourceStack())`. Essentials keeps the
  feature; Tweaks names no Essentials type.
- **Menu.** `TrashStorageMenu`: 36 disposal slots over a fresh `SimpleContainer` per opening, then 27 main + 9 hotbar. Contents are
  destroyed in `removed()`, whether the panel closes or the tab switches (a refused departure keeps them; the cursor rides the
  handoff and is not destroyed). Quick-move uses `StorageTransferPolicy.destinations(index, 36, false)`.
- **Self-classifying menus.** `StorageAccess.classify` asks a menu implementing `StorageAccessProvider` first (deny list still
  applied by menu type id), else falls back to `PlainStorageMenu`'s vanilla topology. `PlainStorageMenu.mainOnly` = the 27 plain
  main slots (container slots 9..35, exact `Slot` class). Equipment and trash menus return it; `EnderStorageMenu` returns storage +
  main while its source is valid; `EmbeddedBackpackMenu` returns `BackpackStorageAccess` (accessible, non-infinite slots; capacity
  from `slot.getMaxStackSize(stack)`). Backpack sort goes through `StorageAccess.nativeStorageSort()`: `MenuSorting.sort` runs
  Sophisticated's own sort instead of the planner, and `advertised` caps the index list at 108 for such stores.

## Inventory planners

The IPN foundation accepts immutable facts, not live ItemStacks. A key must include item identity and every component; tool matching uses a second key omitting only damage. An adapter must supply disjoint physical storage identities, pickup/protection eligibility and capacities intersected with placement filters. These facts are not inferred from generic menu slots.

SortPlanner rejects non-permutations, overflow, insufficient capacity and a restricted destination that prevents ordered packing. No partial plan escapes. MoveAllPlanner merges before using empty slots and keeps remainders at their original source indices. Counts use checked long arithmetic. Neither planner commits or claims rollback safety. The runtime below supplies server snapshots and inspected commit semantics.

## Inventory runtime subset (0.8.0)

Transfer-v1 and refill-v1 are independently versioned optional payload groups; existing food/equipment protocol remains 2. Transfer descriptors contain only container id and server token. The token identifies the exact menu object, classified storage identities and copied full-menu snapshot. An attempt consumes the token. Planner inputs include slot pickup/placement constraints and item/slot capacities. A second full snapshot/topology check precedes committing known vanilla storage slots, followed by normal dirty/broadcast behavior. No arbitrary storage-mod or item-handler callback transaction is enabled; Dank has its explicit adapter below.

Refill state is transient per ServerPlayer object. Hand-specific destroy/use-finish events queue copied facts only for opted-in, unsuspended players. Post-tick checks age, selection, dimension, inventory menu, cursor and the final empty hand. Close/open/toss/lifecycle events clear pending intents. Near-break swaps run only after native operations and preserve both original ItemStack objects. Supply scanning is skipped unless an empty hand has provenance or a held tool is near breaking. No client classes are loaded on dedicated-server registration.

Open, close and dimension-change events revoke snapshot sessions (`SnapshotSessions`) immediately, including menu-object reuse
between publisher ticks. Sorting shares these snapshot and lifecycle guards.

## Inventory actions (0.8.1)

Sort-v1 sends only target group and a complete source-index permutation (at most 108 indices, `StorageTopology.MAX_STORAGE_INDICES`). `MenuSorting` claims a snapshot session and validates it with SortPlanner against server-owned stacks and commits only a complete preflighted result. Vanilla uses inspected Slot/backing classes. Dank uses setItemsDank once then setDirty(false), preserving ghost assignments and auto-sort preference; its existing broadcastChanges/CustomSync path synchronizes oversized counts. Dank snapshots also capture ghost assignments, capacity and auto-sort. Unknown subclasses fail closed.


## Settings service and prediction

The separate optional settings-1 protocol leaves pickup/food protocol "2" unchanged. The server owns catalog, schema fingerprint, session UUID, revisions, permission checks and whole-patch validation. Only Tweaks and sender-validated Essentials registered specs enter the registry. Requests cannot name a file. Reads and writes execute on the server thread. The integrated host is editable without cheats; remote/LAN guests need operator level 2.

COMMON scope remains installation/server-instance-wide. Each config commits independently, saving once before acknowledging authoritative stored/effective values. Unsolicited catalog changes reach subscribed screens. The wire bounds chunks at 24 KiB, messages at 1 MiB, maps/settings at 4096 entries, lists at 1024 elements and strings at 4096 UTF-8 bytes. Duplicate paths, invalid types, stale sessions and replayed requests fail closed.

Slow-fall threshold, forced-fuel routing, pet owner radius and sweep protection are projected to every compatible client independently of Evil Eye Client. Disconnect clears this state. All four callers select by logical Level side; integrated server code always keeps its own snapshot. Startup attribute mutation remains outside the mirror.

## Stable feedback dispatch and physical storage

InterModMessages consumes the IMC queue once. Client senders own pickup/food/cosmetic sinks,
`equipment_screen_v1` and `settings_sink_v1`; only Essentials may contribute `settings_provider_v1`.
Suppliers are evaluated once after sender validation. Physical-client handlers are distribution gated;
SettingsRegistration supplies the registry-aware provider adapter. EquipmentOpenPolicy requires the
captured factory, a player and a negotiated channel.

PlainStorageMenu preserves inventory/Shulker/double-chest special cases, but ordinary menu classes are
classified by physical topology. Exact safe backings remain mandatory; IronChestsBacking recognizes the
inspected regular/trapped tiers without linking optional types. StorageTopology.MAX_STORAGE_INDICES is
shared by classification and both codec directions. Inventory sort protocol 2 makes the widened bound an
explicit negotiation change. Full snapshot, token, carried-stack, validity and commit preflight stay intact.

## Transfer modes (0.11.0)

MATCHING freezes destination item/component keys before planning, then uses the existing merge-first
and empty-slot passes only for those keys. Membership includes full/protected destination stacks;
placement and pickup constraints still control actual movement. Player destination means the existing
27-slot main-inventory group, excluding hotbar, armour and offhand.

The unchanged inventory_transfer version-1 state/request contract remains registered. A separate
optional inventory_transfer_v2 version-2 request adds the mode; its enum wire values are ALL=0 and
MATCHING=1. The client bridge checks hasChannel before sending. The version-1 request always executes
ALL. IMC transfer_request_v2 is Function<CompoundTag, Boolean> with ToPlayer and Matching booleans.
Both senders consume the same transfer/sort snapshot token. Storage classification, preflight, deny
policy, conservation, Dank bulk commits and Iron Chests physical backing rules are unchanged.

## Recipe fill (0.14.0)

Recipe fill's Assembly boundary preserves required cells: no matching present prototype yields MISSING before the pure planner. Preview and server both require the recipe's own match on a filled grid. Client 0.15.2 retains positive Tweaks availability precedence; zero delegates before sending to the native/Dank handler. Pending or rejected requests never start a second executor. Backpack/pouch supplies and Dank supplies are separate transactions and cannot be combined across incomplete recipes.

Viewer -> IMC -> optional `recipe_fill` v1 channel -> own token domain -> complete plan -> one commit.

- **Client (Evil Eye Client).** EMI's selected fill handler is replaced for recipes this mod previews on the open menu.
  The "+" sends one `RecipeFillRequestPayload(container, token, recipe id, amount)`; no items, slots or variants.
- **Bridge.** `integration/client/RecipeFillClientBridge` holds the published token and carried availability bound to the
  menu object and connection, and offers preview, availability and request callbacks by IMC. `RecipeFillPreview` runs the
  same assembly and planner on the client's copies (a MAX request) and caches per menu state id, availability revision and
  recipe. Ownership does not depend on the token, so a spent token refuses instead of falling back.
- **Sessions.** `session/RecipeFillSessions`: per player the eligible menu (`menu/CraftingMenuAccess`: exactly
  `CraftingMenu` (plus subclasses named in `menu/CraftingTableMenus`, e.g. Ars craft), `InventoryMenu`, `EquipmentMenu`), a consume-once token and carried availability totalled per key.
  Published on open, every 10 ticks when availability changed, and right after each attempt; bounded to 512 entries and
  about 256 KiB (`complete=false` beyond). Revoked by `inventory/actions/SnapshotLifecycle` (shared with `SnapshotSessions`).
- **Service.** `RecipeFillService.execute`: claim (spent before any other check), eligibility (alive, not spectator,
  menu valid, empty cursor), server recipe lookup (`RecipeType.CRAFTING`), `planning/CraftingRecipeLayout` (cells for the
  grid size), bind carried sources (`source/CarriedIngredientSources`, priority order, physical aliases removed), plan, check
  the final grid with `recipe.matches`, commit.
- **Assembly and planner.** `RecipeFillAssembly` turns slots into `InventoryPlan.Slot` facts (keys are
  `InventoryStackKey`, capacities from each slot's own rules, carriers locked, storage withdrawal-only) and the plan back
  into stacks. `planning/RecipeFillPlanner` (pure): binary search on batches over a bounded backtracking assignment (one key
  per cell; current key first, then by supply), then withdrawals in order and leftover placement (merge, then empty slots),
  then a conservation, capacity and withdrawal-only self-check. Budget exhaustion is `LIMIT`, never a partial plan.
- **Commit.** `session/RecipeFillCommit`: re-entry guard; preflight menu identity, cursor, every menu slot against its
  planning copy, `mayPickup`/`mayPlace`/capacity of changed slots, and `unchanged()` of every source with withdrawals;
  then source withdrawals, player slots, grid; `slotsChanged` and `broadcastChanges` recompute and sync the result.
- **Sources.** `integration/storage/sophisticated/CarriedBackpackSource` (bound to the stack object, place, wrapper and
  handler; writes with `InventoryHandler.setSlotStacks`) and `integration/storage/enderchests/CarriedPouchSource` (vanilla
  ender inventory through `EnderSourceResolver`, Pouch only), registered by `StorageIntegrations` behind the loader gates.
  Future Dank support would be another source adapter with its own identity, snapshot and bulk-commit proof; none exists.
