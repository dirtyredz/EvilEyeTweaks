# Gotchas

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
- **Client-side `useWithoutItem` also runs** for prediction; the hand handler returns early on clients.
