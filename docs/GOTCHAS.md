# Gotchas

- **Menu identity alone does not expire a transfer session.** A menu object can be reused between
  publisher ticks. Revoke the token on open, close and dimension-change events, even if its slots
  and contents still match. `MenuTransfersGameTests` reproduces close/reuse without an intervening tick.

- **Mixin packages are exclusive and prefix-matched.** Any class under a config's `package` (including
  subpackages) cannot be loaded normally. Keep each feature's mixins in `<feature>/mixin/` and never put
  ordinary classes there. Accessor interfaces (`TrapDoorTypeAccessor`) are the exception you may cast to.
- **`TrapDoorBlock.getType()` is protected** in 1.21.1 (`DoorBlock.type()` is public), hence the
  invoker accessor.
- **`AbstractFurnaceMenu.isFuel`/`canSmelt` are protected.** The furnace mixin shadows `isFuel`;
  GameTests cannot call either and check the test recipes by id instead.
- **Coal is not smeltable in vanilla.** Without the GameTest-only cooking recipes
  (`src/gameTest/resources/data/evileye_tweaks/recipe/`) every coal test would pass with the mod
  disabled. Keep them, and keep the disabled-feature batch that proves the opposite outcome.
- **GameTest settings overrides must use their own batch.** Tests in a batch run concurrently;
  `TweaksConfig.applyDoors/applyFurnace` is global, so only `@BeforeBatch`/`@AfterBatch` around a
  dedicated batch may change it, and `@AfterBatch` must call `TweaksConfig.reload()`.
- **`NeighborNotifyEvent` fires before neighbours update.** The redstone seed has not moved yet when
  peers are set; peers take the source's power state, not the seed's.
- **Fence gates turn to face the player when opened** (vanilla). Peer gates align to the source's
  resulting facing, so read the source after the click, not before.
- **`GameTestHelper.spawn` makes every mob persistent.** Despawn GameTests reset the flag
  (`DespawnState.evileye_tweaks$forcePersistence(false)`) to start from a natural spawn.
- **Generating a chunk inside a GameTest deadlocks unless the noise chunk is prebuilt.** The generator asks the
  live level for structure starts from a worker thread while the server thread waits on the future;
  `FlatBedrockGameTests` builds the noise chunk first with a zero beardifier.
- **A fresh `ServerPlayer` ignores ordinary damage for 60 ticks** (spawn protection). Use a damage source
  that bypasses invulnerability (`genericKill`) when a GameTest needs a hit to land.
- **Health ratios compare in double.** `4f / 20f <= 0.2` is false in float; `PetRules.isInjured` divides
  in double so "20%" means 20%.
- **NeoForge saves the day-time rate in level.dat.** Removing the mod leaves the last rate; reset it with
  `/neoforge day` if ever needed.
- **Client-side `useWithoutItem` also runs** for prediction; the hand handler returns early on clients.
- **A crafting menu without a real block access never computes a result.** `CraftingMenu.slotsChanged` runs
  through its `ContainerLevelAccess`; GameTests bind menus to a placed crafting table, never
  `ContainerLevelAccess.NULL`.
- **`ItemCraftedEvent` fires before the grid is consumed.** `LastCraft` records the pattern there; anything
  that needs the post-craft grid must not use that event.
- **Slow Falling now needs the real fall distance.** The `aiStep` wrap stops vanilla's per-tick reset for players, so
  `LivingFallEvent` cancellation (`SlowFalling.onFall`) is what prevents damage; removing it makes long drops hurt.
- **A server fake player is never simulated server-side** (`isControlledByLocalInstance` is false), so Slow Falling
  GameTests use a `Player` subclass that returns true and tick it themselves. GameTest also closes the template
  with a barrier ceiling one block above its height: open a shaft before dropping from above it.
- **Protocol version 2.** 0.5.0 bumped `TweaksNetwork.PROTOCOL_VERSION` for `crafting_action`; 0.6.0 removed
  that payload but kept "2" so 0.5/0.6 still negotiate. Mixed 0.4 and later simply negotiate no Tweaks payloads
  (all are optional).
- **Curios slots use the stock constructor.** `CuriosEquipmentSlots` builds `CurioSlot` with the full 11-argument
  constructor the stock Curios menu uses (functional over `getStacks()`, cosmetic over `getCosmeticStacks()`), so
  `isItemValid`, equip events and slot extensions stay upstream. A shorter constructor or a plain `Slot` silently
  skips them. Re-check the signature after a Curios bump (contract GameTests: `-PcuriosContractTests`).
- **Topology changes invalidate the session.** The menu fingerprints each handler (identity, stack identities, slot
  count, cosmetic and visible flags) at opening and compares before every click and broadcast; `resetSlots` (called by
  Curios) invalidates only when that comparison actually differs (`EquipmentSessionState`). An invalid session refuses
  clicks and closes through `stillValid`; the server then reopens a fresh panel next tick (`EquipmentMenus
  .reopenAfterLayoutChange`, carrying the cursor, 10-tick flap guard, chat message only if that fails). Do not
  renumber slots under an open screen. Slot-granting curios (EnderChests pouch/bag: +1 slot of the type they are
  worn in) change the layout on every equip and unequip by design.
- **A NeoForge client without Tweaks cannot join** a server running 0.7+: the menu type is in the registry, which is
  synced. Optional payloads do not help here. The pack ships Tweaks on both sides.
- **Cosmetic sync skips fake players.** `CosmeticArmorSync` ignores `FakePlayer`s (no connection); do not rely on a
  snapshot reaching mod-spawned players.
- **The QUICK_MOVE loop lives in `AbstractContainerMenu.doClick`.** Vanilla repeats `quickMoveStack` until it returns
  empty or the slot stops matching, so `EquipmentMenu.quickMoveStack` must return `ItemStack.EMPTY` when nothing moved
  or it loops; it cannot loop itself.
- **`ArmorSlot` is package-private upstream**, hence `EquipmentArmorSlot` (vanilla armour rules, copied as behaviour
  only). Equip rules for cosmetic slots are `canEquip`, without the real slot's binding-curse restriction.
- **NeoForge copies only `PlayerPersisted` on clone.** The cosmetic document lives in persistent data, so
  `CosmeticArmorLifecycle` copies it on `PlayerEvent.Clone` itself; a respawn without that loses everything.
- **Creative CLONE in the equipment menu honours `ICurioSlotExtension.getCloneStack`**, like the stock menu; skipping it
  would clone items Curios wants stripped.

- **Double-chest identity matters.** CompoundContainer's two delegates are private; the inventory-actions accessor verifies exact known halves and rejects identical aliases before bulk mutation. It does not recurse into unknown compound storage.
- **Use-finish precedes held-result replacement.** Refill only queues intent there and commits at post tick, preserving bowls/bottles and TreeFeller's live tool reference. Null-hand destroy events are crafting, not hand use.

## Inventory actions (0.8.1)

Dank slots share a dummy container. Never group by that container or apply repeated setItemDank writes: auto-sort can rearrange later sources. Preserve ghosts, enforce getMaxStackSizeSensitive and LockedSlot restrictions, and retain native extended-count sync. Creative inventory wrappers use inventory-menu indices, not inventory backing indices.


## Settings transport

COMMON configs are not synchronized by NeoForge. Never use a joining client's local TOML as the server catalog or overwrite it with remote values. getRaw() is for stored editor values; get() is effective runtime state. Explicitly enforce ListValueSpec size ranges as well as validators. Prediction mirrors must select by logical side even in an integrated server. Attribute caps are never reapplied from the runtime mirror. Dedicated GameTests do not establish rendered controls or real client/server packet exchange.

If both a settings save and its rollback fail, the editor rereads and validates the owned config file before publishing reconciled snapshots. If disk state cannot be established, editing becomes read-only and the failure is explicit; it never reports a successful commit.

GameTestServer grants operator level 0 through its ordinary op helper. Permission-level tests must add an explicit level-2 ServerOpListEntry and remove it in teardown; otherwise an apparent successful op still cannot edit settings.

## Stable feedback

- Never add a second incoming IMC listener: FML streams consume messages, including those rejected by a
  downstream filter. Settings provider/sink messages belong in InterModMessages alongside equipment.
- Menu shape alone does not prove commit safety. Only inspected exact physical backings may use the plain
  path. Iron Chests Dirt/custom slots fail closed; Dank remains adapter-only. Recheck exact optional backing
  names and inherited setItem semantics when updating Iron Chests.
- The 108 storage-index limit is shared by classifier and request/state codecs. Sorting now negotiates
  version 2, so a 0.9 client never receives a list its 81-index decoder cannot read.
- Boundary regressions exercise the complete request/state codecs, including both state lists at 109,
  rather than only their shared helper. PlainStorageGameTests covers 27/45/54/81/108 slots and requires a
  fresh reopen token to complete a conserving transfer. Its physical-menu fixture is not a live Iron
  Chests integration run.

- **Do not replace the v1 transfer registration when changing modes.** Keeping it alongside the optional
  v2 request lets old clients retain ALL. Do not append a mode byte to a v1 packet. Matching uses the
  original destination keys, including components; an empty destination accepts nothing in MATCHING.

## Embedded storage tabs

- **Source locking.** The source item is bound by location (inventory slot or `curio|<id>|<index>`), item kind, owner/code,
  backing identity and size, re-validated before every click, direct quick-move and broadcast. Block three paths: pick-up
  of the source slot (`SourceLockedSlot`), SWAP on its hotbar number key, and SWAP with the offhand (40). Do not weaken any
  of the three; each lets the player drop the item the menu depends on.
- **`ChestHelper.getCapacity` is a level code, not a slot count.** Size the Ender Bag with
  `InventoryInternal.getContainerSize()`; the backing array can be larger than what is accessible.
- **Modrinth Maven version numbers resolve to the Forge file.** Forge, Fabric and NeoForge files share `1.21.1-1.0`; pin
  EnderChests (`h1wflNQi`) and ShetiPhian Core (`qWurdalj`) by Modrinth version id in `gradle.properties`.
- **Registry compatibility.** `evileye_tweaks:equipment_storage` is a registry entry: server and client both need 0.12.0.
  Old Client + new Tweaks keeps the equipment panel and native storage screens; new Client + old Tweaks has no storage tabs.
- **Mock GameTest players** need an accept-all ad-hoc channel set (`GameTestFixtures.mockPlayer`) once a storage mod is on
  the runtime classpath: their join-time payloads (Sophisticated Core `sync_recent_crafted_results`, ShetiPhian Core
  `team_sync`) otherwise abort `PlayerList.placeNewPlayer`.
- **`FakePlayer.openMenu` is a no-op.** Tests that switch menus use `PanelTestPlayer`, whose `openMenu` really switches.
- **Storage menus enrol in sort/move-all only through `StorageAccessProvider` (0.13.0).** Classification still fails closed for
  any menu that does not implement it; the provider must honour the source lock (Ender returns nothing once its source is invalid).
- **Trash contents are destroyed on leave** (close or tab switch); the cursor is not, it rides the handoff. A refused departure
  keeps both. Never rely on the disposal slots to persist.
- **`StorageKind.TRASH` is only ever sent to clients that requested it** (via `equipment_trash`). Do not add TRASH to any
  unsolicited storage-v1 state: a 0.12 client cannot decode it.
- **Backpacks over 108 slots (Netherite: 120):** the sort index list is capped at `StorageTopology.MAX_STORAGE_INDICES` (108) for
  native sort, so the middle-click key over a storage slot past 108 does nothing; the rail button still sorts the whole backpack.

## Recipe fill (0.14.0)

- **A missing required ingredient is not a blank cell.** Assembly must refuse MISSING when a required cell has no matching present prototype. Empty planner sets mean intentionally blank cells only. Both preview and server also check the recipe's own final-grid match.

- **Never build a hidden backpack menu or write to an unopened backpack.** `BackpackContainer`'s constructor and writes to a
  backpack without `STORAGE_UUID` create storage. `CarriedBackpackSource` skips such backpacks (they are empty).
- **Menu indices cannot name external slots.** Planner slot ids are transaction-local; carried sources map list indices to
  their own physical slots. Do not reuse sort/transfer's 108-index wire bounds for hidden storage.
- **Previews need carried availability.** Without the published state an external-only recipe looks unfillable and the "+"
  stays disabled; the state is published when the menu opens, not only after a click.
- **A spent or pending token must refuse, not fall back.** Ownership comes from the preview (menu and recipe supported on a
  negotiated connection), never from token presence, or EMI's native fill would run as a second transfer.
- **A `CraftingMenu` subclass is not a crafting table until named.** Fills match the exact vanilla class; Ars Nouveau's craft glyph opens
  `EffectCraft$CustomWorkbench` (its `stillValid` needs no table block), which `integration/ArsNouveauIntegration` names by class string (registered into `CraftingTableMenus` when Ars is loaded). A
  newly reported "+ sees Dank but not the backpack" in some mod's portable crafting window: read the server's `Recipe fill menu ...
  not eligible (... craftingGrid=false)` line for the class, then add it in an `integration/` adapter.
- **Fake players have no channel.** `Connection.hasChannel` throws on a fake player's connection (null netty channel);
  `RecipeFillSessions` skips fake players before asking.
- **Result slots are derived.** GameTest multisets exclude `ResultSlot`s; the fill never takes the output.
- **Storage contract tests are opt-in and not among build-host's fixed commands.** `CarriedStorageFillGameTests` compiles and runs only
  with `-PstorageContractTests`; build-host's `evileyetweaks-gametest` does not pass it.
- **Worn-storage contract needs both opt-in flags.** `-PstorageContractTests -PcuriosContractTests` also compiles
  `src/wornStorageGameTest` (Iron backpack in the Curios `back` slot, Pouch in `belt`, as the pack carries them). Sophisticated
  finds Curios-worn backpacks through an identifier set it refreshes only after game tick 99, so a fresh test world must be aged
  first (`agedWorld`) or the worn backpack is invisible.
- **EMI computes the "+" `canFill` once, in the widget constructor,** and ignores clicks while it is false; it does not re-ask
  when carried availability arrives later. A button built before the state payload (or before a preview) stays dead until EMI
  rebuilds the widgets.
- **build-host syncs from a mapped directory.** A linked worktree under `.worktrees/EvilEyeTweaks/<branch>` is not a mapped root;
  sync the branch by ref from the main checkout (`anu_sync {ref: "<branch>"}`).

## Dank on a dedicated-server client (0.14.2)

Dank Storage keeps contents in server saved data: its item handler capability (`DankItemCapability.lookup`) returns an empty
inventory whenever `ServerLifecycleHooks.getCurrentServer()` is null, i.e. on every client connected to a dedicated server (singleplayer
works because the integrated server exists). Any client-side scan through `Capabilities.ItemHandler.ITEM` (Building Gadgets 2's preview
colouring) therefore sees carried Danks as empty. `integration/dank/remote` registers a read-only provider fed by the optional
`dank_contents` payload. It works only because `neoforge.mods.toml` orders Tweaks BEFORE `dankstorage`: item capability providers are
asked in registration order and the first non-null answer wins, and Dank's provider never returns null. Our provider answers null
(deferring to Dank) whenever a local server exists or the Dank was not reported. Never make the handler writable.

## Load-bearing for DankRecipeTransfer

DankRecipeTransfer (separate mod, no compile dependency) recognises the equipment menus by name (its `EquipmentMenuLayout`):
`io.github.dirtyredz.evileyetweaks.inventory.equipment.EquipmentMenu` and
`io.github.dirtyredz.evileyetweaks.integration.curios.CuriosEquipmentMenu`. Renaming or moving either silently breaks its
crafting-grid detection; change DankRecipeTransfer in the same step. `DankRecipeTransferContractTest` guards the names.
