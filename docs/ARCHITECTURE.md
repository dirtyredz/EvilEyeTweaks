# Architecture

## Shape

One mod, independent feature packages. Each feature owns a pure policy, a thin adapter to the game,
and its own mixin package and mixin config. Nothing is shared between features except the config
snapshot holder; there is no central tick handler.

## Side and data boundaries

- All decisions run on the logical server. The furnace policy also runs during client-side menu
  prediction (vanilla calls `quickMoveStack` on both sides), but it only answers a question; the
  menu's server result is authoritative and no client-side transaction exists.
- Door propagation runs only for `ServerLevel`s.
- No registry entries. Saved data (0.4.0) is limited to entity NBT keys: `evileye_tweaks:orb_values` on
  experience orbs and `evileye_tweaks:despawn` on mobs that picked something up or came from a spawner;
  NeoForge itself saves the day-time rate in level.dat. Removing the mod drops the keys (a clump then loads
  as one vanilla orb of its total, which vanilla saves as a short) and leaves the last day rate set.
- One command: `/treefelling toggle` (any player; toggles a player tag).
- One optional client-to-server payload (0.5.0): `crafting_action`. The server never trusts the request beyond
  "which action, which slot": it re-reads the open menu and moves only real items. `inventory/crafting/client/
  CraftingSender` is the only class that touches client code; `ClientSinks` links it only on a physical
  client, when Evil Eye Client asks for it.
- Two optional server-to-client payloads (0.3.0): `pickup_receipt` and `food_snapshot`, registered
  `optional()` under protocol "1" and sent only to connections that negotiated them. Vanilla clients
  connect normally.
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
