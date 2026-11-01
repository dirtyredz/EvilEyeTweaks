# Decisions

Newest first.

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
