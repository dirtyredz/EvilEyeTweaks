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
