# Upstream contracts

Behaviour was studied from the exact jars the Evil Eye NeoForge pack pinned (migration cache
`artifacts/evil-eye-pack/migration/neoforge-1.21.1/cache/mods/`) by disassembly of behaviour only. All
three are **All Rights Reserved**: no code, translations or assets were copied; this mod is an
independent implementation under MIT.

| Jar | SHA-256 | Licence |
|---|---|---|
| `fuelgoeshere-1.21.1-1.2.0.jar` (JDKDigital, CurseForge 659090 / file 6003423) | `8ff10fba0f261537af9717fe3d3c0d53a179db1b354b2d62e0cd20b0e41e0101` | All Rights Reserved |
| `doubledoors-1.21.1-7.5.jar` (Serilum, CurseForge 348831 / file 9255519) | `378216c5b294d66975c8e1cbe01bb814af0f61426e9d3e515f535810a20e08e5` | All Rights Reserved |
| `collective-1.21.1-8.69.jar` (Serilum library, CurseForge 342584 / file 9362915) | `716dd3e126da37a9cd4afb05120d2bd77f9f6c4750a80df0b7cacec5e39721e8` | library; only Double Doors depends on it in the pack |

## Fuel Goes Here 1.2.0

Observed: a `@WrapOperation` on `AbstractFurnaceMenu.canSmelt` inside `quickMoveStack`. Returns
`false` when the stack `isFuel`, is in `fuelgoeshere:forced_fuels` (default coal, charcoal), and the
fuel slot (index 1) is empty or holds the same `Item` with `count < maxStackSize`; otherwise calls the
original. A second mixin targets Iron Furnaces' container.

Ours: same decision table (`ForcedFuelPolicy`), same seam, same tag id. Difference: no Iron Furnaces
hook (not in the pack).

## Double Doors 7.5

Observed:

- Config defaults: doors on, fence gates off, trapdoors off, recursive on, distance 10, empty
  comma-separated blacklist, mod-compatibility check (Quark) on.
- Hand: `BlockStateBase.useWithoutItem` at return; skipped when the `OPEN` value did not change, when
  the player is crouching, or when the door/trapdoor set type cannot open by hand. Always uses the main
  hand. Swings the main hand after a sync.
- Classification by class (`DoorBlock`, `TrapDoorBlock`, `FenceGateBlock`) gated by the category
  switches and blacklist (registry id strings).
- Upper door half normalized to the lower half. Peers: blocks within ±1 x/z and ±0 (doors) or ±1
  (others) y of each member, `BlockPos.closerThan(seed, distance)` (strict Euclidean), same
  `Block.getName()` component as the seed; recursion depth-first with visited lists.
- Mutation: doors via `DoorBlock.setOpen(entity, level, state, pos, open)`; trapdoors
  `setBlock(OPEN, flags 10)`; gates only when facing equals or opposes the source's, `setBlock(OPEN +
  FACING = source facing, flags 10)`. The seed is skipped.
- Villagers: `InteractWithDoor.rememberDoorToClose` (propagate current state) and the `DoorBlock` in
  `closeDoorsThatIHaveOpenedOrPassedThrough` (propagate the closing state), via local capture.
- Redstone: `NeighborNotifyEvent` on server for buttons, levers and (weighted) pressure plates; first
  supported block among the six orthogonal neighbours, then the 3x3x3 cube; propagates the power
  state. Global `prevpoweredpos` list (only close after an open) and `prevbuttonpos` map (process every
  second button notification).

Ours, deliberately different:

- Re-entry: an operation-scoped per-dimension guard instead of none.
- Redstone: per-dimension transition tracking instead of dimensionless alternating caches (same
  observable result; see DECISIONS).
- Villager seams: no local capture; the close seam wraps the exact `setOpen` invocation.
- Traversal: iterative BFS with a visited set and unloaded-chunk exclusion (upstream read unloaded
  positions, which loads chunks).
- Trapdoors: a waterlogged trapdoor also schedules its water tick, as vanilla's own toggle does.
- Dropped: the Quark compatibility check (no Quark in the pack) and the extra arm swing.

## Pick Up Notifier 21.1.1 and AppleSkin 3.0.9 (server halves, 0.3.0)

Studied as part of Evil Eye Client's contracts (see that repo's `docs/upstream-contracts.md` for the
jars, hashes and licences: MPL-2.0 and The Unlicense). Server behaviour observed:

- Pick Up Notifier: `ItemEntityPickupEvent.Pre` at HIGH copies the stack; at LOW, when another
  listener set `canPickup`, it sends the taken amount as a stack message; otherwise it predicts a
  partial pick-up from free slots and sends an entity message; `Post` reports when partial pick-ups are
  off. Server config: partial pick-ups on, backpack integration on.
- AppleSkin: `LivingTickEvent.Pre` for server players; sends saturation on any change and exhaustion
  on a change of 0.01 or more, as two payloads, to players with the channel; per-UUID maps cleared only
  on login.

Ours: only the absorbed-amount receipt (the take packet covers the rest, see DECISIONS), regardless of
the `canPickup` result; one food payload with both values, on player tick, per player object, removed
on logout. Optional payloads, own namespace.

## Wave 4 (0.4.0)

| Jar | SHA-256 | Licence |
|---|---|---|
| `attributefix-neoforge-1.21.1-21.1.3.jar` (Darkhax) | `b2b20f3d44e824071284c14de3f4d3323d420e1c450040b339a5c37d2c382ad4` | LGPL-2.1 |
| `Companion-1.21.1-NeoForge-6.3.0.jar` (Snownee) | `beb3b58710f8897274fe31277fb06cbb86a65ee1198dec7cdbe6f388c1f5f8bc` | All Rights Reserved |
| `FallingTree-1.21.1-1.21.1.11.jar` (RakSrinaNa) | `b07cb3fe67d1f3bb66daf8836373614153790cfaa8c64fadbf53479d1b33cc54` | LGPL-3.0 |
| `flatbedrock-neoforge-87.0.0.jar` (Sunekaer) | `0a7dc68a9d0c943bc9451a7ee476cb7f17c5c2facd3c9af188d2d06ea6a7bbbf` | MIT |
| `hourglass-1.21-1.3.0.0-beta1.jar` (LavaBucket) | `89f0eb655f0e6262775f1007f1ea9d92580dff7b7a167885d8f36df9658e6f9d` | LGPL-3.0-or-later |
| `Clumps-neoforge-1.21.1-19.0.0.1.jar` (Jaredlll08) | `b524ccdace2ef8fd19f5b2074f7de1103ac5065c52553f064c00e098346c293e` | MIT |
| `letmedespawn-neoforge-1.21.1-1.26.10.2.jar` (frikinjay) | `62086f1e0dc89bb2d784fb75bf2fea37925a6cc1c24b9b3e3d686f2901183e17` | LGPL-3.0 |
| `almanac-neoforge-1.21.1-1.26.10.3.jar` (library of Let Me Despawn) | `53367bb59e890bb11975cb9e630996c9c9373b6fe139328da7547c0eca365e22` | LGPL-3.0 |

Behaviour was read from bytecode (`javap`); all code here is our own.

- **AttributeFix:** at load complete, for every `RangedAttribute` reads `config/attributefix/<ns>/<path>.json`
  (Prickle); only max health, armor, toughness, attack damage and knockback default to `modify_range` with
  max 1,000,000. The pack's `config/attributefix.json` is the pre-1.21 format and was never read. *Ours:* the
  same five maxima at common setup (earlier, still before any world).
- **Companion:** config is Kiwi's `companion-common.yaml` (all defaults). Shoulder: vanilla drops removed in
  `Player.aiStep`/`hurt`; drops on sleep, powder snow, head under water, fall > 4, hit > 0.5 (raw amount),
  landing exactly where a jump started. Follow: `teleportToAroundBlockPos` replaced by a 25-try search
  (3 horizontal, 1 vertical, not adjacent, not in front of the owner, then heightmap/ground fallbacks).
  Chunk unload: `PersistentEntitySectionManager.tick` before `processUnloads`. Portals/respawn: every loaded
  entity of the origin level (up to `maxEntityCramming`) owned and following, or leashed to the player.
  Owned pets need the owner within 3 blocks to use a portal alone. Injured (<= 20%): no target goals, drop
  monsters/golems, teleport behind the owner on hurt (600-tick cooldown); `isAlliedTo` true for own pets.
  *Ours, deliberately different:* travellers come from a per-level owned-mob index plus leashed mobs within
  10 blocks of where the player left (no sweep of every entity); respawn uses the player's real respawn
  position from `PlayerRespawnEvent`; the End-exit case rides on the respawn event with the portal switch;
  hits are read from `LivingIncomingDamageEvent`; game rules dropped (see DECISIONS); no debug interaction;
  no IndyPets check (not in the pack).
- **FallingTree:** `BlockEvent.BreakEvent`; logs = `#logs` minus `stripped*`; tool = `AxeItem` or `axe_dig`;
  26-neighbour walk (logs only from logs, same block; warts within 4 horizontally; roots); scan limit
  counts every tree block, size limit the breakable ones; top breakable log needs one leaf/wart face
  neighbour; breaks via per-log break event, `playerDestroy`, `removeBlock`; wear `n - 1` plus vanilla's
  one; leaf breaking via neighbour notifications with a 4-tick countdown. *Ours, deliberately different:*
  one scan instead of two (FallingTree scanned in its cancel check and again to break); breadth-first
  depth instead of its stack-like queue order (only matters when durability truncates the felling); a
  scheduled leaf is checked only if it is still leaves; ties for the top log are deterministic; the
  toggle command is `/treefelling`; no enchantment (FallingTree ships none).
- **Flat Bedrock:** mixin on `VerticalGradientConditionSource` accessors: `bedrock_floor` false-at-and-above
  becomes `aboveBottom(1)`, `bedrock_roof` true-at-and-below `belowTop(1)`. *Ours:* the same anchors, but
  only where `apply` builds the condition, so the codec round-trips the data-pack values.
- **Hourglass:** Overworld only; day = tod > 23500 or < 12500; boundary-split step; accumulator in memory;
  per-tick time packet; minus-one compensation; sleep feature off (vanilla sleep, no clock, no messages);
  weather effect SLEEPING active even with the feature off. *Ours:* NeoForge day-time rate (see DECISIONS);
  no `/hourglass` command; no time overflow wrap; other effects (all NEVER) not implemented.
- **Clumps:** any two live orbs merge; award merges into the first orb in a 1-block box; touch ignores
  `takeXpDelay`, fires `PickupXp`, sets the delay to 0, pays each (value, count) through Mending, saves
  `clumpedMap`. Its own `ValueEvent`/`RepairEvent` API had no listener in the pack (closure scan). *Ours:*
  same rules; vanilla count kept at 1 so vanilla code sees the total; payout stops offering orbs to
  Mending once nothing is damaged; no API events.
- **Let Me Despawn:** restores the pre-pick-up persistence after `setItemSlotAndDropWhenKilled` (named mobs and
  `mobNames` excepted); drops picked slots and an enderman's carried block before the far/idle discards;
  dispenser armour counts as a pick-up; spawner/trial-spawner mobs flagged at `finalizeSpawn`/spawner hooks and
  their `setPersistenceRequired` ignored; trial mobs held while their spawner counts them (a 7x7-chunk search
  when the spawner position is unknown). *Ours:* spawner flags from `FinalizeSpawnEvent` (NeoForge fires it for
  every spawner spawn, with the trial spawner block entity); an unknown trial position counts as released
  instead of searching chunks; no `equipItemIfPossible` hook (vanilla routes through the hooked method); no
  commands or config menu.

## Crafting Tweaks 21.1.11 (server half, 0.5.0; removed in 0.6.0)

The crafting-grid actions were ported in 0.5.0 and removed in 0.6.0 (owner decision: unused); see DECISIONS.
The jar hashes recorded then: `craftingtweaks-neoforge-1.21.1-21.1.11.jar`
`0964fefc4a07120a53232b2d934fac4baf15fdaa99b69add30a18a642bc1cf98`, `balm-neoforge-1.21.1-21.0.66.jar`
`6be660e1f6d169553bf44f66d4f78bb9e96a1d66ce108d9608819e3ce6bfba34` (both All Rights Reserved).

## Cosmetic Armor Reworked 1.21.1-v1 and Curios 9.5.1 (0.7.0)

Behaviour study only; see Evil Eye Client's `docs/upstream-contracts.md` for the full CAR surface and the plan
(`artifacts/minecraft-mods/jobs/2026-11-01-equipment-screen-plan/`).

| Jar | SHA-256 | Licence |
|---|---|---|
| `cosmeticarmorreworked-1.21.1-v1-neoforge.jar` (CurseForge 237307 / 5610814) | `6328049755735159c55f5918ac301cff53a8d8790c3fe63e32e7d8a0e37f123f` | not recorded; behaviour only |
| `curios-neoforge` 9.5.1+1.21.1 (compile-only API, `maven.theillusivec4.top`) | resolved from Maven | not recorded here |

- **CAR parity.** Kept: four slots (storage 0..3 = feet..head), one item per slot with `canEquip`, skin flags, the
  appearance rule (skin hides, else cosmetic, else real), drop-with-inventory unless keep-through-death (pack value
  false). Changed: owned schema and key; the file's `Hidden` string is retained only as opaque `Legacy` metadata and is
  not reinterpreted as render flags. Dropped: `/coshat`, `/clearcosarmor`, CAR's separate menu and payloads.
- **Curios 9.5.1 surfaces used.** `CuriosApi` handler lookup, `ICuriosItemHandler` stacks and cosmetic stacks,
  `ICuriosMenu` (implemented so `resetSlots` reaches the menu), `CurioSlot` (full constructor), `ICurioSlotExtension`
  (`getCloneStack`), the slot type's visibility, cosmetic and render-toggle flags, `SPacketSyncRender` (sent to
  tracking players and self after a render flag change). Not used: Curios's own menu paging (`maxSlotsPerPage`).

## IPN replacement subset (0.8.0)

The approved owner amendments are active for refill: offhand plus identical-first, tagged same-kind tool selection. Consumption matches all components, spare selection uses main inventory only and post-tick writes preserve nonempty remainders. Move-all uses the independently implemented merge-first planner. This historical subset lacked sorting and Dank bulk storage; 0.8.1 connects both below. No upstream code or assets were copied.

## Inventory actions (0.8.1)

Round-4 sorting follows DEFAULT/SEARCH_TAB: localized custom name (blank last), first item-identity search rank (missing -1), tooltip-ordered enchantments, damage, localized display name, ordered potion effects, then supported component values and stable ties. Inspected IPN 2.2.5 component behavior includes sorted shared keys, map size, typed NBT, text contents/siblings, map/dyed values, projectiles, enchantment score and potion score. No upstream implementation, translations or assets copied. Dank Storage 20 (CurseMaven 335673/7539725) exposes the bulk setItemsDank/setDirty(false) seam.

## EnderChests 1.21.1-1.0 and ShetiPhian Core 1.21.1-1.1 (0.12.0)

NeoForge files by Modrinth version id: EnderChests `h1wflNQi` (sha1 `ff47e1a4ff4f2633706b0657c098eabbf09530da`), ShetiPhian
Core `qWurdalj`. Inspected by disassembly; compile-only. The version number alone resolves to the Forge file.

- **Pouch (Ender Pouch)** `ItemEnderPouch.openInventory`: gated by config `allowEnderPouch`; opens a vanilla 3-row chest
  menu over `player.getEnderChestInventory()`. There is no owner or code: it is the player's own ender inventory.
- **Bag (Ender Bag)** `ItemEnderBag.openInventory`: reads `StackHelper.getOwnerID` and `getCode`; no owner/code shows the
  "corrupted" message; `allowPublicBags` gates public bags; opens via `ContainerProviders$EnderBag` ->
  `ContainerEnderChest` over `ChestHelper.getChest(level, owner, code)`. 54 hideable slots; the accessible size is
  `InventoryInternal.getContainerSize()`. There is no owner-equals-player check.
- **`IOpenable` / `IOpenable$Type`**: Type is NONE, EITHER, BAG or POUCH; `test` matches an item against a type.
- **`EnderChests.CURIO_SCANNER`**: `BiFunction<LivingEntity, Type, Pair<String, ItemStack>>`; the string is
  `curio|<id>|<index>`; the default returns null (no Curios).
- **`ChestHelper`**: `getChest(...)` returns the shared `InventoryInternal`; `getCapacity(...)` returns a level code, not a
  slot count.
- **`Configs.ACCESS_SETTINGS`** fields used: `allowEnderPouch`, `allowPublicBags`.

## Sophisticated Backpacks 3.26.20.2244 and Core 1.5.28.2458 (0.12.0)

Compile-only (Modrinth Maven, loader-gated). Surfaces used: `BackpackContainer` (constructed over the real backpack context;
the embedded menu overrides `stillValid`, `storageAccess`, `getType`, `openSettings`, `storageKind`, `storageSession`,
`storageCapacity` and `lockedMenuSlot`; everything else is native), `BackpackContainer.openSettings` ->
`BackpackSettingsContainerMenu`. Closing the settings menu sends an empty `BackpackOpenPayload`, which reopens a native
`BackpackContainer` over the context; `PlayerContainerEvent.Open` is how `BackpackSettingsReturn` notices it and swaps in the
embedded menu. Re-check these when the pins move.

Upgrade surface (same pins): `EmbeddedBackpackUpgradeGameTests` (opt-in storage contract) pins what Evil Eye Client 0.15.0's Backpack
dock relies on, with no server change: upgrade slots and upgrade-container slots are addressed by native slot ids beyond
`menu.slots` (they live in `upgradeSlots`, resolved by `getSlot`); installing or removing an upgrade through those ids creates or
removes `getUpgradeContainers()` entries (crafting container: 9 grid slots + result); the enabled flag set through
`setUpgradeEnabled` / the client-data packet persists in the backpack; removing an upgrade while its container is open loses nothing.

Added for 0.13.0 (same pins: sophisticated-core 1.21.1-1.5.28.2458, backpacks 1.21.1-3.26.20.2244): `StorageContainerMenuBase.sort()`
(native storage sort, run by `MenuSorting` instead of the planner), `isStorageInventorySlot`, `isInfiniteSlot`,
`isInaccessibleSlot` (storage-slot filtering in `BackpackStorageAccess`) and `StorageInventorySlot.getMaxStackSize(ItemStack)`
(per-slot capacity incl. stack upgrades).

## Evil Eye Essentials `/trashcan` and the trash-v1 channel (0.13.0)

- **Essentials contract (read, not imported).** A Brigadier root literal `trashcan` on the server's live command dispatcher; the
  trash is offered iff the node exists and `node.canUse(player.createCommandSourceStack())`. Essentials is unchanged and keeps
  its feature switch and permissions. IMC token `trash` (client bridge request) maps to the `equipment_trash` channel; a
  connection without it returns false and Evil Eye Client runs `/trashcan`.
- **Channel `equipment_trash` v1** (optional, playToServer): `EquipmentTrashRequestPayload(containerId: varint, negative rejected)`, runs
  `EquipmentStorageTransitions.request(player, id, Target.TRASH)`. Refusals reuse the storage-v1 state payload. The storage-v1
  request/state wire format is unchanged (`Target` token "trash" exists but is never sent by a client over storage-v1).
  Opening data of the trash menu: storage header plus capacity varint 36.

## Recipe fill surfaces (0.14.0)

- **Sophisticated Core 1.5.28.2458 / Backpacks 3.26.20.2244:** `PlayerInventoryProvider.runOnBackpacks` (selection; handler
  `main` index = inventory index), `ModCoreDataComponents.STORAGE_UUID` and `LINKED_STORAGE_ENDPOINT` (skip unopened and
  linked backpacks), `BackpackWrapper.fromStack` (cached per stack object in `StorageWrapperRepository`),
  `InventoryHandler.getSlots/getStackInSlot/isSlotAccessible/isInfinite/extractItem(simulate)`,
  `getInventoryPartitioner().getPartBySlot(i) instanceof IInventoryPartHandler.Default` (plain physical slot), and
  `InventoryHandler.setSlotStacks(Map, Set)`: sets every stack, then updates slot NBT and saves once (when persistent), then
  runs change listeners; no extraction or slot-change upgrade runs. Re-check all of these when the pins move.
- **EnderChests 1.21.1-1.0:** the Pouch's backing is `player.getEnderChestInventory()`; access needs
  `Configs.ACCESS_SETTINGS.allowEnderPouch`; worn Pouches through `EnderChests.CURIO_SCANNER`.
- **Vanilla 1.21.1:** `CraftingMenu` and `InventoryMenu` grids are `CraftingContainer` slots whose writes call
  `slotsChanged` (result recompute); `ShapedRecipe.getWidth/getHeight/getIngredients`, `ShapelessRecipe.getIngredients`,
  `Recipe.isSpecial`, `CraftingInput.of` and `recipe.matches` for the final check.
