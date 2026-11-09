# Features

All behaviour runs on the logical server. Since 0.7.0 the mod registers a menu type, so NeoForge clients must have it
installed to join (the pack ships it on both sides); other rules still show their results to any client.
Settings: `config/evileye_tweaks-common.toml`. Since 0.3.0 the server also produces two kinds of data
for Evil Eye Client (pick-up receipts, food snapshots, cosmetic armour); clients without Evil Eye Client never use them. Since
0.4.0 the mod also holds the pack-wide gameplay rules below (attributes through despawning).

## Forced-fuel routing (`inventory/furnace/`, since 0.1.0)

Shift-clicking a stack from the player inventory into a furnace, smoker or blast furnace (and any
modded menu that inherits `AbstractFurnaceMenu.quickMoveStack`):

| Incoming stack | Fuel slot | Result |
|---|---|---|
| fuel, in `fuelgoeshere:forced_fuels` | empty | goes to the fuel slot even if it could be smelted |
| same | same item, room left | tops up the fuel slot; any overflow then follows normal routing |
| same | full, or a different item | normal routing (smeltable goes to the input) |
| not in the tag, not fuel, or feature off | any | vanilla routing |

- Default tag: `minecraft:coal`, `minecraft:charcoal`. Logs are not forced. Data packs extend the tag
  in the `fuelgoeshere` namespace, so existing pack data keeps working after Fuel Goes Here is removed.
- The fuel-slot comparison is by item only. A same-item stack with different components (a renamed
  coal) is routed to fuel, the slot merge refuses it and nothing moves; items are never lost.
- The menu still moves the items: slot callbacks, results and client sync are vanilla.
- Setting: `[furnace] forceFuelRouting = true`.
- Not covered: furnaces with their own menu code (Iron Furnaces' factory/generator modes; not in the
  pack).

## Paired doors (`doors/`, since 0.2.0)

When a supported block changes `OPEN`, matching blocks nearby are set to the same `OPEN` value (never
toggled independently). Triggers:

- **Hand:** a successful hand interaction that changed `OPEN`. Crouching opens only the clicked block.
  Iron doors and iron trapdoors stay hand-inoperable. Cancelled or failed clicks change nothing.
- **Villagers** (and any mob using vanilla door AI): opening a door, and closing it behind them.
- **Redstone:** a lever, button, pressure plate or weighted pressure plate turning on or off next to a
  supported block. The source's first supported neighbour is the seed (the six orthogonal neighbours
  first, then the surrounding cube); vanilla moves the seed, the peers follow. Each on/off transition
  propagates once; "off" only propagates after this source propagated "on". Wire, observers and other
  circuits are not synchronized.

Rules:

- Supported by class: `DoorBlock`, `TrapDoorBlock`, `FenceGateBlock` and their modded subclasses
  (Create Deco doors and trapdoors, Macaw doors). Blocks that merely have an `OPEN` property are not
  (Dramatic Doors short/tall doors, Macaw garage doors keep their own mechanics).
- Matching: same block display name as the seed (so oak pairs with oak, not spruce).
- Doors search the 8 horizontal neighbours at the lower half's height; gates and trapdoors the 26
  surrounding positions. A door's upper half counts as its lower half.
- With chaining on, members within a Euclidean distance strictly less than the radius of the seed
  join, through any number of steps. Unloaded chunks are never loaded or read.
- Doors change through the door's own `setOpen` (sound, both halves, subclass behaviour). Trapdoors and
  gates change `OPEN` with a client update. Gates change only when parallel or opposite to the
  source and turn to face the source's way; perpendicular gates still connect the chain. Waterlogging
  and every other property are preserved.

Settings (`[doors]`, defaults = Double Doors 7.5 defaults):

| Key | Default | Meaning |
|---|---|---|
| `enableDoors` | `true` | sync doors |
| `enableFenceGates` | `false` | sync fence gates |
| `enableTrapdoors` | `false` | sync trapdoors |
| `enableRecursiveOpening` | `true` | follow chains, not only direct neighbours |
| `recursiveOpeningMaxBlocksDistance` | `10` (1-64) | chain radius, strict |
| `doorBlockBlacklist` | `[]` | block ids that never sync |

Not carried over: Double Doors' Quark compatibility check (Quark is not in the pack) and its arm swing
on sync (vanilla already swings for the click).

## Pick-up receipts (`pickup/`, since 0.3.0)

The server half of Evil Eye Client's pick-up log (replacing Pick Up Notifier's server side).

- During `ItemEntityPickupEvent.Pre` the stack is copied first (highest priority) and compared last
  (lowest priority). Whatever another listener took in between (a backpack, Dank Storage's pick-up
  modes), or the whole stack when a listener discarded the entity, is sent to that player as a
  receipt (the stack, its count being the amount).
- What reaches the player inventory is not receipted: the vanilla take packet already reports it, with
  NeoForge's real amount (partial pick-ups included).
- Sent only to clients that negotiated the optional `evileye_tweaks:pickup_receipt` payload. Nothing
  moves or changes items.
- Setting: `[pickup] backpackReceipts = true`.

## Food snapshots (`food/`, since 0.3.0)

The server half of Evil Eye Client's food overlays (replacing AppleSkin's sync).

- After each player tick, the player's saturation and exhaustion are sent when they changed since the
  last values that player received (any saturation change; exhaustion steps of 0.01 or more). A new
  login or respawn sends fresh values.
- Sent only to clients that negotiated `evileye_tweaks:food_snapshot`. The client never writes them
  into its food data; vanilla's own sync is unchanged.
- Setting: `[food] syncFoodSnapshots = true`.

## Client hand-off (`integration/`, since 0.3.0)

On the client, the payload handlers pass the values to sinks a client mod registers through inter-mod
messages (`pickup_receipts`: `Consumer<ItemStack>`; `food_snapshots`: `BiConsumer<Float, Float>`), so
no mod compiles against another. Without a registered sink the payloads are dropped. Cosmetic armour display uses
`cosmetic_armor_display_v1` (`BiConsumer<UUID, CompoundTag>`) the same way (see the next sections).

## Attribute limits (`entity/attributes/`, since 0.4.0)

The maxima of `minecraft:generic.max_health`, `generic.armor`, `generic.armor_toughness`,
`generic.attack_damage` and `generic.attack_knockback` become 1,000,000 (minima stay vanilla), as
AttributeFix 21.1.3 did. Applied once during common setup on both sides, before any world loads, so saved
values above the vanilla caps are never clamped. `[attributes] attributeLimits` (`namespace:path=min,max`
entries, restart to change); unknown or malformed entries are logged and skipped.

## Pets (`entity/pets/`, since 0.4.0)

Companion 6.3.0's rules with its defaults (`[pets.*]`):

- **Shoulder pets** no longer drop on any fall, water, hit or creative flight. They leave on a fall of
  more than 4 blocks, a hit of more than 0.5, the head under water, sleeping, powder snow, or a jump in
  place (landing where the jump started). Touching water and creative flight keep them.
- **Following:** a pet that falls behind teleports to a spot behind or beside its owner (25 tries within
  3 blocks, then at ground level below). A following pet in a chunk that is about to unload is moved to
  its owner first. Through any portal or dimension change, out of the End, and to the respawn point after
  death, the owner's following pets (not sitting, leashed or riding) and animals on the owner's lead come
  along (at most `maxEntityCramming`). Owned pets only use a portal on their own with the owner within
  3 blocks. Horses follow only with `alwaysTeleportHorses`.
- **Injured pets** (at or below 20% health) start no fights and drop monsters and iron golems; when hurt
  again they break off and move 3 blocks behind the owner (at most every 30 seconds).
- **Sweeping attacks** spare the attacker's own pets.

Not carried over: Companion's `petFriendlyFire` and `immortalPets` game rules (both at their defaults,
which change nothing) and its operator debug interaction.

## Tree felling (`world/trees/`, since 0.4.0)

FallingTree 1.21.1.11 with the pack's settings (`[trees]`): breaking a log of a tree (`#minecraft:logs`,
not stripped) with an axe (an `AxeItem` or anything that can `axe_dig`) breaks the whole tree at once.

- The tree: the same kind of log connected through any of 26 neighbours, wart blocks and shroomlights
  within 4 blocks of the broken log (at most one block above the top log), and mangrove roots. Leaves are
  not felled; the top log needs at least one leaf (or wart block) beside it, so log buildings are safe.
- Limits: more than 500 blocks are not scanned and more than 100 (besides the broken log) are not felled;
  an action-bar message says so and only the broken log breaks.
- Furthest blocks break first, each with its own break event (claims and protection apply), the player's
  tool for loot, stats and exhaustion. Tool wear is one point per log in total; a nearly broken tool
  fells only as many logs as it has durability left.
- Crouching breaks one log; creative players never fell; `/treefelling toggle` switches it per player
  (the `fallingtree-disabled` tag, so FallingTree toggles carry over).
- Fast leaf decay: leaves next to a block that just became air are checked about 5 ticks later, so a
  felled canopy disappears within seconds (placed leaves never decay).

## Flat bedrock (`world/bedrock/`, since 0.4.0)

New chunks get one flat bedrock floor (and one flat Nether roof), as Flat Bedrock 87.0.0 did: the
`minecraft:bedrock_floor` and `minecraft:bedrock_roof` surface gradients collapse to their outer layer in
every dimension whose noise settings use them. Existing terrain is unchanged. `[bedrock] flatBedrock`.

## Slow Falling threshold (`entity/slowfall/`, since 0.6.1)

Players with the vanilla Slow Falling effect (any source: Everlasting Abilities' ability, potions, Ars glyphs)
float only after falling more than `[movement] slowFallingMinDrop` blocks (default 3.0, 0 = vanilla). Stairs,
slabs and small step-downs use normal gravity. Fall damage stays prevented while the effect lasts, even for
a drop that began before the float engaged. Mobs and mounts keep vanilla behaviour. The server projects this setting to compatible clients for prediction.

## Day length (`world/time/`, since 0.4.0)

Hourglass 1.3.0.0 with the pack's settings (`[time]`): Overworld days (after 23500 or before 12500) run
at half speed, nights at vanilla speed, through NeoForge's day-time rate (saved in level.dat, synced to
clients so their sky moves smoothly). A tick that crosses dusk or dawn is split between the two speeds.
Sleeping works as vanilla. While someone in the Overworld sleeps, rain and thunder pass at the time speed
(`weatherEffect = "SLEEPING"`). Nothing happens with `doDaylightCycle` off.

Not carried over: Hourglass's `/hourglass` command, its smooth-sleep feature and potion/hunger/random-tick/
block-entity effects (all off in the pack).

## Experience orbs (`entity/experience/`, since 0.4.0)

Clumps 19.0.0.1 (`[experience] clumpOrbs`): orbs of any value merge on vanilla's once-a-second merge scan
and when experience is awarded where an orb already is; touching a clump absorbs it all at once with no
pick-up delay. Mending repairs per original orb value, so totals and repairs match separate orbs. Orbs
saved by Clumps (`clumpedMap`) load with their true totals.

## Despawning (`entity/despawn/`, since 0.4.0)

Let Me Despawn 1.26.10.2 with the pack's settings (`[despawn]`):

- Picking up an item (or being given armour by a dispenser) no longer makes a mob persistent, except named
  mobs and `corpse:corpse`. When such a mob despawns, what it picked up drops (unless cursed with
  vanishing), and so does an enderman's carried block, which no longer keeps it either.
- Mobs from monster spawners (blocks and minecarts) ignore later persistence requests unless named. Mobs
  from trial spawners are not made persistent and despawn once their trial spawner no longer counts them.
- Peaceful-difficulty despawning is vanilla. Saves from Let Me Despawn/Almanac convert on load.

## Cosmetic armour (`inventory/cosmeticarmor/`, since 0.7.0, replaces Cosmetic Armor Reworked's storage)

- Four cosmetic slots per player (head, chest, legs, feet), one item each, accepting what the real slot accepts
  (`canEquip`); taking an item out is always allowed. They change appearance only: no attributes, no enchantments
  or armour value. A skin mask (4 bits) per player hides the armour at a position, real and cosmetic.
- Stored in the player's persistent data under `evileye_tweaks:cosmetic_armor_v1` (schema in ARCHITECTURE); an
  unreadable document is never overwritten.
- Death: cosmetic armour drops with the inventory unless keepInventory is on or `[cosmeticArmor] keepThroughDeath`
  is true (default false); the vanishing curse destroys it. It is copied to the new player on clone.
- Sync: an optional `cosmetic_armor` payload to negotiated clients: the player's own on login, respawn, dimension
  change and every change; others' when they start tracking; a removal on logout. Fake players are skipped.
- Import: Evil Eye World Migration hands a converted document in through `cosmetic_armor_import_v1`; it is accepted
  only into a player with no cosmetic data, the same receipt is a no-op, anything else is CONFLICT or INVALID.
- Settings: `[cosmeticArmor] shown = true` (draw cosmetics on players; off keeps every stored item and the panel
  still edits it), `keepThroughDeath = false`.
- Not ported: CAR's `/coshat` and `/clearcosarmor` commands.

## Equipment menu (`inventory/equipment/`, `integration/curios/`, since 0.7.0)

- One server menu, `evileye_tweaks:equipment`, holding the result and 2x2 crafting grid, real armour, the inventory,
  hotbar and offhand, four cosmetic armour slots and, with Curios present, every visible curio type's functional
  and cosmetic slots at once (no editing-layer switch). Slot indices are fixed per session (see ARCHITECTURE).
- Opened by Evil Eye Client's panel request (the Curios key or inventory button there); refused when the player is
  dead or a spectator or has more than 512 curio slots. No recipe book. Closing returns the grid and the cursor.
- Curio slots are Curios's own slots, so validation, equip events, binding curse and slot extensions behave as in
  Curios's screen. Only types visible in GUIs are listed; a type without cosmetics has no cosmetic slot; creative
  clone honours `ICurioSlotExtension.getCloneStack`.
- Shift-click: from inventory/hotbar to the matching empty armour slot, an empty offhand, functional curio slots,
  then between inventory and hotbar; never into cosmetic slots; from any other slot to the inventory.
- A change of the curio topology (slots added or removed, handler replaced, visibility changed) closes the open
  panel safely and, since 0.11.1, opens a fresh one over the new layout next tick with the cursor stack carried over
  (e.g. an EnderChests pouch worn in a belt slot grants one extra slot, so taking it out is a real change). A
  Curios "slots reset" with an unchanged layout leaves the panel alone.
- Visibility: the client can set the skin mask and the render flag of curio slots (where Curios allows toggling);
  the server validates the session first.
- Without Evil Eye Client the menu closes at once; Curios's own screen is unaffected.


## Inventory actions (0.8.1)

Server-authoritative sorting and move-all cover known vanilla storage, with sorting of the player main inventory only. Dank Storage 20 adds both directional transfers and sorting through its inspected bulk seam. All operations preflight the full menu snapshot, token, identity, liveness, cursor, topology, capacities and filters. The server never trusts client stack data. Independent [sorting] and [transfer] enabled switches and transfer.deniedMenus narrow support. Refill remains unchanged.

Refill is negotiated and suspended while a GUI is open. Native consumption refills the selected hand or offhand from the main inventory, matching full components; nonempty remainders and manual drops do not trigger it. Near-break tools prefer identical matches, then the best tagged same-kind spare; the worn tool is retained.


## Settings service (0.9.0)

Evil Eye Client can inspect and edit this COMMON spec and an Essentials provider through the optional settings service. Hosts and level-2 operators may Apply validated changes; other users inspect read-only values. Each provider saves independently with revision conflicts and explicit failure responses. New settings appear automatically. Gameplay decisions generally change on the next event; flat bedrock affects new terrain, leaf scheduling affects new decisions, and attribute limits need coordinated process restarts. Slow-fall and three other client prediction decisions now receive authoritative server values without rewriting local TOML.

## Stable feedback (0.10.0)

Ordinary/trapped Iron Chests copper, iron, gold, diamond, crystal and obsidian tiers support sort and move-all.
Dirt stays excluded. Any otherwise eligible menu over a recognized physical backing follows the same exact
slot/player topology checks, up to 108 storage indices. Dank retains its specialized adapter.
Install Tweaks 0.10 on both sides for sorting: optional inventory_sort protocol 2 prevents old 81-index
clients from receiving larger lists. Mixed versions do not negotiate sorting. Other protocols are unchanged.
Equipment screen and settings-provider/sink callbacks now share the single incoming IMC dispatcher.

## Matching transfers (0.11.0)

With Client 0.9.0, either move button uses matching item+component stacks on click and ALL on
Shift-click. Matching tops up compatible stacks before putting matching overflow into empty slots;
an empty destination moves nothing. Both directions use storage and the 27-slot main inventory.
Older Client requests retain ALL. All existing eligibility, denylist, token and storage safeguards apply.

## Recipe fill from carried storage (`inventory/recipefill/`, since 0.14.0)

Recipe availability (0.14.5) requires every ingredient and a final recipe match; partial cogwheel supplies report missing. With Client 0.15.2 and Dank Recipe Transfer 0.2.2, zero Tweaks availability delegates to Dank's EMI handling, including equipment 2x2 menus. A single click does not combine partial backpack/pouch and Dank supplies.

With Evil Eye Client 0.14.0 and EMI (including recipes JEI shows through EMI's bridge), the recipe "+" fills the crafting
grid from the grid itself, your main inventory and hotbar, your carried Sophisticated Backpack and your Ender Pouch.
- Grids: crafting table, the vanilla 2x2 inventory grid and the equipment panel's 2x2 grid. Other menus (including modded
  subclasses of the vanilla ones) keep the viewer's own fill.
- Recipes: registered ordinary shaped and shapeless crafting recipes. Special recipes (dyeing, map cloning...) and anything
  the viewer shows under a synthetic id keep the viewer's own handling. Shaped patterns go to the top-left corner.
- Amounts, as EMI defines them: "+" adds one batch to a grid that already holds the recipe (a grid holding anything else
  counts as zero and is cleared); Shift fills as many batches as fit; Ctrl alone is an ordinary "+".
- Order: the grid's own items, then inventory (main before hotbar), then the backpack, then the Pouch. Exact item and
  component identity; a variant already in the grid is kept, otherwise the most plentiful one is used.
- Backpack: the one Sophisticated's open key would open (inventory or Curios back slot). Only accessible, non-infinite,
  plain storage slots give items; stack-upgraded slots work. A backpack that was never opened is skipped (its storage is
  never created). Linked-storage backpacks are skipped.
- Pouch: your own ender inventory, only while a Pouch is worn or in the inventory and `allowEnderPouch` is on. Ender Bags
  are never used.
- All or nothing, decided on the server: items displaced from the grid go back to the player inventory (merged first);
  the backpack and Pouch only ever give items. If leftovers do not fit, or anything changed, nothing moves. The fill never
  takes the result or crafts. The backpack and Pouch items themselves are never ingredients.
- Without Client 0.14.0, the `recipe_fill` channel or EMI, and for unsupported recipes or menus, the viewer's own fill is used.
- No config switch of its own (it needs Client 0.14.0 to be asked at all).

## Panel Trash Can and panel sort (0.13.0)

- **Trash Can tab.** With Evil Eye Client 0.13.0 and Evil Eye Essentials (which owns `/trashcan`) the panel gains a Trash Can
  tab (red themed by Client): 36 disposal slots over your inventory. Whatever is in the disposal slots is destroyed when you
  leave the tab or close the panel. Available only while `/trashcan` is usable for you (Essentials' feature switch and
  permissions apply). Client without the channel falls back to running `/trashcan`.
- **Sort and move-all on the panel.** Middle-click sort and move-all now work in the equipment panel (main inventory) and its
  storage tabs: Ender (sort + both transfer directions), Trash (main inventory only, never the disposal slots), Backpack
  (transfers by the shared planner, sort by Sophisticated's own sort so no-sort/memorised slots are honoured).

## Embedded Backpack and Ender tabs (`inventory/equipment/storage/` and `switching/`, since 0.12.0, server side)

With Evil Eye Client 0.12.0 the equipment panel gains Backpack and Ender tabs (this mod supplies the server menus; the
screens are Client's). Both sides need 0.12.0 (the menu type is a registry entry).
- Backpack tab: your first Sophisticated Backpack (worn or in the inventory) opened as Sophisticated's own menu, so
  upgrades, sorting and sync are native. The settings screen returns to the tab, not to a plain backpack screen.
- Ender tab: an Ender Pouch (your own ender inventory, only while the EnderChests config `allowEnderPouch` is on) is used
  first; otherwise an Ender Bag (shared by owner and code; refused when corrupted, or public while `allowPublicBags` is
  off; transferred bags keep working). Worn (Curios) before inventory. Size is the bag's real accessible size, 1..54.
- Source lock: the item the tab is open on cannot be picked up, swapped by its hotbar key or offhand, and if it moves,
  changes or is removed the tab refuses clicks and closes.
- Nesting rule: backpacks, Ender Pouches and Ender Bags cannot be put into ender storage (existing ones can be taken out).
- Switching tabs keeps the screen open and the cursor item in hand. Since 0.13.0 the storage tabs take sort and move-all (see above); in 0.12.0 they did not.
- Fallback: without Sophisticated Backpacks or EnderChests (or with an old Client or Tweaks) there are no storage tabs;
  Client's square launchers open the native screens as before.
