# Features

All behaviour runs on the logical server; clients without the mod still see the results.
Settings: `config/evileye_tweaks-common.toml`. Since 0.3.0 the server also produces two kinds of data
for Evil Eye Client (pick-up receipts, food snapshots); clients without it never receive them.

## Forced-fuel routing (`furnace/`, since 0.1.0)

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
no mod compiles against another. Without a registered sink the payloads are dropped.
