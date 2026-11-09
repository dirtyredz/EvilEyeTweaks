# Decisions

## 2026-11-08 - Preserve required cells at Assembly (0.14.5)

Empty planner sets retain their intentional-blank meaning. Assembly refuses MISSING before planning if a required ingredient matches no present prototype, and preview uses the same final recipe-match guard as the server. Dank remains a separate executor: Client's pre-send zero-availability delegation selects it; no fallback after sending, and no combining incomplete backpack/pouch and Dank supplies.

Newest first.

## 2026-11-07 - Recipe fill: own token domain, server-planned, withdrawal-only carried sources (0.14.0)

**Decision.** (1) The recipe fill has its own token store and optional `recipe_fill` v1 channel, sharing only lifecycle
revocation (`SnapshotLifecycle`) with sort and transfer. (2) Requests carry only container, token, recipe id and amount; the
server resolves the recipe and plans from live state, then checks the final grid with `recipe.matches`. (3) One selected
backpack (Sophisticated's first) and one Pouch (worn before inventory; never a Bag) are sources, withdrawal only; leftovers
go to the player inventory or the fill is refused. (4) Only plain physical slots are withdrawn: Sophisticated's default
partition, written in one `setSlotStacks`, and the vanilla ender inventory. (5) Client hooks EMI at the return of
`EmiRecipeFiller.getFirstValidHandler` (see Client's decisions). **Why:** (1) sort and transfer spend all their tickets
together and their snapshot and 108-index bounds serve another operation; (2) the server never trusts client items, and a
token-bound copy of hidden storage would only add staleness, since planning and commit run in one server tick; (3) inserting
into storage runs filters, voiding and upgrades and makes no-space refusals unpredictable; aggregating every carried
container blurs carrier and source identity; Bags are shared with other players; (4) `extractItem` fires extraction
upgrades and slot writes fire slot-change upgrades between writes, so a half-written state would be observable; unknown
partitions are excluded rather than trusted. **Rejected:** widening `StorageAccess.classify` or the sort payloads;
viewer-supplied variant choices (the server keeps the grid's variant, else the most plentiful); a hidden backpack menu (its
constructor mutates state); a config switch (the client asks only when both sides are 0.14.0); using DankRecipeTransfer.

## 2026-11-07 - Panel Trash Can, trash-v1 and self-classifying menus (0.13.0)

**Decision.** (1) The trash tab is authorised by the live `/trashcan` command node (root exists and `canUse`) through
`TrashCanAdapter`, not by an Essentials IMC provider. (2) It is requested over its own optional `equipment_trash` v1 channel,
not as a new `storage-v1` target alone. (3) Panel menus classify themselves (`StorageAccessProvider`); the embedded backpack
sorts with Sophisticated's own sort. **Why:** (1) no Essentials change, the same test the client already uses, and Essentials'
feature switch and permissions apply for free; (2) an old server would fail to decode an unknown target token, whereas an
unknown channel is simply not negotiated, so 0.12 peers never send or receive TRASH; (3) classification by vanilla topology can
never recognise the panel's own menus (the cause of dead middle-click sort), and native backpack sort honours no-sort and
memorised slots that the planner would break. **Rejected:** an Essentials IMC provider (couples releases, needs an Essentials
change); a storage-v1 target only (breaks old servers); widening `PlainStorageMenu.classify` to the panel menus (it fails closed
on purpose); planner-based backpack sort.

## 2026-11-06 - Embedded storage tabs: separate menu, native reuse (0.12.0)

**Decision.** (1) Backpack and Ender storage are their own menu type `evileye_tweaks:equipment_storage`, not slots in the
equipment menu; the backpack tab is Sophisticated's native `BackpackContainer` with only `getType`, `stillValid` and
`openSettings` overridden (owner ruling, option B). (2) Embedded ender storage refuses nestable items (backpacks, Ender
Pouches, Ender Bags) going in; existing ones can be taken out. (3) No "Open full view" control: native Sophisticated
controls live in the embedded backpack tab itself, and Ender items have no native controls. (4) Rollout is coordinated
Tweaks + Client 0.12.0 because the menu type is a registry entry; the optional `equipment_storage` v1 channel is negotiated
separately. (5) Worn pouches and bags are found with EnderChests' own `CURIO_SCANNER` (null without Curios) instead of an
`integration/curios` resolver; location strings stay `curio|<id>|<index>`. (6) EnderChests and ShetiPhian Core are pinned by
Modrinth version id. **Why:** a native backpack keeps upgrades, sorting and sync correct with no reimplementation; one
shape per menu keeps cursor, topology and validity simple; the nesting rule stops a container being stored inside its own
chain; the native scanner avoids a second Curios resolver that could disagree with the mod. **Rejected:** a full-view escape
as a substitute for native controls; a reimplemented backpack grid; extending the equipment menu with storage slots; Maven
version numbers (see GOTCHAS: they resolve to the Forge file).

## 2026-11-05 - Transfer v1 and v2 are separate optional channels; one snapshot session serves transfer and sort

**Decision.** `inventory_transfer` (version 1: state and the ALL-only request) stays registered unchanged; matching
transfers (0.11.0) arrive as an additional optional `inventory_transfer_v2` (version 2) request carrying the mode
(ALL=0, MATCHING=1). Sort is its own `inventory_sort` group. Server side, all three are driven by one neutral
`inventory/actions/SnapshotSessions` store (token, lifecycle revocation, consume-once `claim`, publisher registry);
transfer and sort register publishers and claim sessions, and the client holds the single server token in
`SnapshotTicket`. **Why:** a newer server must keep old clients' v1 contract working, and negotiating v2 by channel
presence needs no protocol bump; one session type keeps the security-critical claim/validate preamble in one place
instead of two copies. **Rejected:** widening the v1 payload with a mode (breaks old clients and the unchanged-v1
contract); leaving sort inside `MenuTransfers`
(transfer and sort imported each other).

## 2026-11-02 - Slow Falling threshold by wrapping vanilla's own checks (0.6.1)

**Decision.** A mixin on `LivingEntity` wraps the two `hasEffect(SLOW_FALLING)` calls: in `aiStep` (vanilla resets
`fallDistance` every tick while the effect lasts) it reports "no effect" for players, so the real fall distance
accumulates; in `travel` (the 0.01 gravity clamp) it reports the effect only when `fallDistance` exceeds
`slowFallingMinDrop`. A `LivingFallEvent` listener cancels fall damage for players with the effect, because the
distance is no longer reset. **Why:** it uses vanilla's own fall tracking (client and server both compute it, so
prediction matches with no packets, no per-player state and no per-tick handler), and it is any-source because the
check is on the effect, not on Everlasting Abilities. Cost: two extra comparisons on calls vanilla already makes.
**Scope:** players only (the complaint is walking; mobs keep vanilla). **Tradeoffs:** farmland trampling and other
`fallOn` effects now see the real distance of the last fall (previously always 0 under Slow Falling); the threshold
is read from each side's own config. **Rejected:** a per-tick player handler that tracks a drop counter (extra state
and work); overriding gravity through the GRAVITY attribute (would also change normal gravity and need modifier sync);
a server-only change (the local player simulates its own gravity, the server never would).

## 2026-11-01 - Cosmetic armour and the equipment menu are owned here (0.7.0)

**Decision.** Cosmetic armour is cosmetic-only (appearance, no stats) and stored in this mod's own player
document `evileye_tweaks:cosmetic_armor_v1`; one server menu (`evileye_tweaks:equipment`) holds armour, cosmetic
armour, the 2x2 grid, the inventory and every Curios slot, so both curio layers are editable simultaneously and a
single cursor and slot-index space exist. Death follows the inventory (drops unless keepInventory or
`keepThroughDeath`); the vanishing curse destroys. Evil Eye Client supplies the screen; this mod never names a
client class. **Why:** the consolidation ruling retires Cosmetic Armor Reworked (CAR); a combined view over CAR's
separate menu cannot share a cursor. Persistent data under a versioned key keeps the owned schema independent of
CAR's file and lets migration prove an import by receipt. **Rejected:** a CAR-backed companion menu (keeps the
dependency); paging curios server-side as Curios's screen does (breaks stable slot identities, so the
client scrolls a viewport over all slots); renumbering slots live on a topology change (the session closes and
reopens instead); a CurioSlot subclass or reimplementation (the real constructor keeps validation, events and
extensions upstream). **Tradeoffs:** a NeoForge client without Tweaks 0.7+ cannot join, because the menu is a registry
entry; a menu invalidated by a topology change must be reopened.

## 2026-11-01 - Optional payloads stay on protocol "2"

**Decision.** The cosmetic armour snapshot and the two equipment requests are new payloads on the existing optional
channel; `PROTOCOL_VERSION` stays "2". **Why:** an optional channel negotiates by presence, and 0.5/0.6/0.7 all
share the same pick-up and food payloads; bumping would split working pairs. The registry entry is the one change
that does gate joining.

## 2026-11-01 - Crafting-grid actions removed (0.6.0)

**Decision.** `inventory/crafting/` (rotate, balance, spread, clear, refill last, compress/decompress, stack
crafting), its payload, the `crafting_sender` hand-off to Evil Eye Client and the `[crafting]` config are removed.
**Why:** owner ruling, the controls are unused; recipes are filled with EMI's "+" (and DankRecipeTransfer for
Dank storage), which neither uses these actions nor shares code with them. **Tradeoff:** `PROTOCOL_VERSION`
stays "2" so 0.5.x and 0.6.x keep negotiating the pick-up and food payloads; the version is not reused for a
different payload set, because only a payload was removed. The 0.5.0 entry below records the original design.

## 2026-11-01 - Crafting actions run here; the client mod only asks (0.5.0)

Crafting Tweaks' grid actions are server work (they move items), so they live in `inventory/crafting/` and
Evil Eye Client sends requests. Tweaks owns the payload and hands the client mod a plain
`BiPredicate<String, Integer>` sender by inter-mod message, keeping both mods free of compile dependencies.
Stack crafting repeats vanilla's result click instead of a second crafting algorithm. Furnace routing moved
to `inventory/furnace/` beside it so the package root stays at ten entries. **Rejected:** a client-side
implementation through clicks (rotate, balance and compress cannot be expressed as vanilla clicks without
many round trips and races); per-mod grid providers (no pack-used grid needs them yet).

## 2026-11-01 - Wave 4 packages nest under entity/ and world/

The plan named seven top-level feature packages (`attributes/`, `pets/`, `trees/`, `worldgen/bedrock/`,
`time/`, `experience/`, `despawn/`). Beside the existing seven entries that would put fifteen at the
package root, so they are grouped by what they act on: `entity/{attributes,pets,experience,despawn}` and
`world/{trees,time,bedrock}`. Each keeps its own mixin package and mixin config.

## 2026-11-01 - Day length through NeoForge's day-time rate

Hourglass advanced the clock itself, took one tick back so vanilla's +1 landed on its value, and sent a
time packet every tick; clients without Hourglass then saw the sun step. NeoForge 21.1 has a per-level
rate (`ServerLevel.setDayTimePerTick`) that it saves and syncs, and its clients advance at that rate.
We set the rate for the current period (and the split value for the one tick that crosses dusk or dawn),
so time packets go out only when the rate changes. Consequence: the rate is saved in level.dat and stays
if the mod is removed; `/neoforge day` would be overridden at the next tick. Rejected: Hourglass's
compensation scheme (per-tick packets, other mods see time minus one during the tick event).

## 2026-11-01 - Owned save formats with read-only conversions

Clumps' `clumpedMap` and Let Me Despawn/Almanac's mob keys are read on load and never written; orbs and mobs
save under `evileye_tweaks:orb_values` and `evileye_tweaks:despawn`. The converted trial world had five
clumped orbs and no despawn keys. Keeping the upstream key names would have needed no conversion but would
leave our data in another mod's format. Rejected: a one-off world converter (the read path converts
unloaded chunks whenever they load, with no separate step to forget).

## 2026-11-01 - Companion's game rules become config

`companion:petFriendlyFire` (true), `immortalPets` (false) and `alwaysTeleportHorses` (false) were at their
defaults in the converted world. The first two change nothing at those values and are not implemented;
the third is `[pets.follow] alwaysTeleportHorses`. Registering game rules in another mod's namespace was
rejected.

## 2026-11-01 - Keep FallingTree's player tag

`/treefelling toggle` uses the `fallingtree-disabled` player tag, so a player's earlier choice carries over;
like the `fuelgoeshere` tag, it is a plain string, not an impersonated mod id.

## 2026-11-01 — Client data goes out as optional payloads and comes in through inter-mod sinks

Tweaks owns the pick-up receipt and food snapshot payloads (server producer and client handler); the
client handler passes immutable values to sinks Evil Eye Client registers by inter-mod message. Neither
mod is on a Maven repository, so a compile dependency could not resolve on CI; IMC needs no shared
classes. Rejected: registering the same payload ids in both mods, reflection, a published API jar.

## 2026-11-01 — Receipts only for what other mods absorb

Pick Up Notifier predicted partial pick-ups on the server because Forge reported the whole stack.
NeoForge 21.1 reports the real amount in the take packet, so the client logs inventory pick-ups from
that and receipts cover only what a backpack took during the event. Rejected: porting the free-slot
prediction (less exact, and it needed client-side de-duplication).

## 2026-11-01 — Redstone transitions are level-scoped, not alternating caches

Double Doors keeps two global (dimensionless) position caches and processes every second button
notification. That mixes equal coordinates across dimensions and depends on vanilla emitting exactly
two notifications. We track "this source propagated on" per dimension and propagate once per real
transition; state is removed on release and on level unload. Observable behaviour is the same
(including: a source that was already on before a restart closes nothing when switched off).
Rejected: re-propagating on every notification (an unpowered lever placed next to a door would close
doors the player opened by hand).

## 2026-11-01 — Keep upstream name-based door matching

Peers match the seed by block display name, as Double Doors does. It is the parity contract; a switch
to registry ids or explicit groups would change which modded doors pair and needs its own acceptance.

## 2026-11-01 — One mixin config per feature

A mixin config's package must hold only mixins, and a package prefix covers its subpackages, so a
single config at the mod root is impossible without moving all mixins into one shared package. Each
feature keeps `<feature>/mixin/` and its own `evileye_tweaks.<feature>.mixins.json`
(the plan named a single `evileye_tweaks.mixins.json`).

## 2026-11-01 — Keep the `fuelgoeshere:forced_fuels` tag id

The tag stays in the removed mod's namespace so existing data packs and KubeJS scripts extending it
keep working. Shipping a resource in that namespace does not impersonate the mod (no mod id, no
classes). Consequence: the pack must not list `fuelgoeshere` in pack_test `removedMods`.

## 2026-11-01 — Iron Furnaces hook omitted

Fuel Goes Here also mixes into Iron Furnaces' container. Iron Furnaces is not in the pack, so the
optional dependency and mixin are left out; add an adapter only if the pack adds it.

## 2026-11-02 - Stage IPN policies before mutation

The approved replacement uses server-owned mutation through explicit storage adapters. The initial pure planners deliberately have no runtime registrations. Tool selection follows the owner amendment: identical item/components except damage first, then same tool kind, higher tier, remaining durability and inventory order. Consumption accepts selected-hand and offhand use provenance, exact components, largest supply stack and inventory-order ties. Main inventory indices 9..35 are the only supply candidates. These policies do not establish provenance by themselves.

## 2026-11-02 - Restrict atomic commits to understood physical storage

The no-storage-mod-dependencies rescope does not establish safe commit semantics for every Slot or capability implementation. This release subset accepts exact known vanilla menu, slot and backing classes, including distinct double-chest halves through a read-only accessor. It preflights a complete copied plan before writes; arbitrary handlers and callback rollback are excluded. Default menu exclusions additionally reject virtual/process families. Sorting parity and Dank's bulk seam remain inactive rather than substituting registry-id sorting or repeated Dank slot writes.

Tool-kind matching uses vanilla tool item tags. The Tier API's attack bonus provides the tier ordering (wood/gold tie), then remaining durability and index; unknown non-tiered implementations tie at tier zero. This is explicit, bounded behavior rather than reflection into optional mods.

## Inventory actions (0.8.1)

The IPN cutover uses client-local ordering and authoritative physical-store commits. Keep complex/virtual storage excluded under the round-2 rescope. Dank is the sole optional storage compile dependency, loader-gated and resolved from CurseMaven; no local jar dependency. Kotlin remains a pack dependency for other consumers.


## 2026-11-02 - One settings service, separate protocol

Tweaks owns server editing for both owned COMMON specs; Essentials contributes via JDK/NeoForge IMC. No sibling compile dependency or arbitrary file editing. Keep pickup/food protocol "2" and add optional settings-1. Revisions and whole-patch validation are per config; partial provider outcomes are explicit. COMMON scope remains instance-wide. Prediction uses a small connection projection selected by logical side, never the physical distribution; attributes remain startup-only.

## 2026-11-02 - Stable feedback (0.10.0)

Unify IMC at the existing dispatcher instead of reordering draining listeners. Preserve registry ownership
and physical-client gating. Admit ordinary menus by topology while retaining exact backing recognition;
Iron Chests 16.0.7 uses inherited physical item-list mutation, unlike Dank. Bound storage to 108 and bump
only optional sorting negotiation to version 2 rather than silently widening an old client's decoder.
No optional compile dependency, instance update or upstream repin is introduced.

## 2026-11-03 - Matching by default, explicit ALL, compatible requests

Owner rule: plain Client click moves only types already present in the destination; Shift-click moves
all. Freeze full item/component identities before planning and reuse merge-first placement, including
empty slots for matching overflow. Preserve the v1 ALL request and state; add a separately negotiated
v2 request rather than breaking old clients by replacing their channel version. No adapter changes,
client-predicted moves, hotbar expansion or sorting protocol changes are needed.
