# Features

All behaviour runs on the logical server; clients without the mod still see the results.
Settings: `config/evileye_tweaks-common.toml`. Since 0.3.0 the server also produces two kinds of data
for Evil Eye Client (pick-up receipts, food snapshots); clients without it never receive them. Since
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
no mod compiles against another. Without a registered sink the payloads are dropped. Since 0.5.0 the
hand-off also runs the other way: a client mod's `crafting_sender` message (a `Consumer<BiPredicate<String,
Integer>>`) receives this mod's crafting sender on a physical client.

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

## Crafting-grid actions (`inventory/crafting/`, since 0.5.0; server half of the Crafting Tweaks replacement)

Evil Eye Client's crafting keys and result right-click send `evileye_tweaks:crafting_action` (optional,
server-bound: menu id, action, menu slot). The server checks that the menu is the player's open, valid menu
and that the feature is on, then acts; a stale or invalid request does nothing.

- Grids: any menu showing one `CraftingContainer` (crafting table, player inventory, modded menus built the
  same way). Rotate (clockwise and back) turns square grids; balance evens each item over the cells already
  holding it; spread also fills empty cells (the most concentrated item gets them); clear moves the grid into
  the inventory and leaves what does not fit, force clear drops it at the player. Totals never change.
- Refill last: the pattern of each player's latest craft (recorded when the result is taken) is refilled from
  the main inventory, one item per cell, or as many rounds as fit; cells holding something else are skipped.
- Compress: the hovered player-inventory stack is crafted 3x3 (else 2x2) into what the server's recipes make,
  once, as far as that stack goes, or for every stack of that item; results the denylist names (sandstone and
  iron trapdoor) are never made. Decompress: one item alone in the grid, into its parts. A craft whose
  result and remainders would not fit is not made. With `compressRequiresCraftingGrid` (pack: on) only while
  a crafting grid is open.
- Stack crafting: repeats the vanilla result click until the cursor holds a full stack or the grid runs out,
  so the menu consumes inputs, returns remainders and fires crafting events itself.
- Settings: `[crafting] craftingActions = true`, `compressRequiresCraftingGrid = true`,
  `compressDenylist = ["minecraft:sandstone", "minecraft:iron_trapdoor"]`.
- Not covered: modded grids with their own containers (AE2 terminals and the other Crafting Tweaks grid
  providers), "transfer to grid".
