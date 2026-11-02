# Evil Eye Tweaks

Small server-authoritative gameplay tweaks for the Evil Eye pack, NeoForge 1.21.1 (21.1.265),
Java 21. Mod id `evileye_tweaks`, package `io.github.dirtyredz.evileyetweaks`. MIT licensed.

It replaces upstream mods with independent implementations of the behaviour the pack uses
(several upstream jars are All Rights Reserved; for the open-licence ones the behaviour was studied, and
no code or assets were copied from any of them):

| Feature | Replaces | Since |
|---|---|---|
| Forced fuels (coal, charcoal) shift-click into the furnace fuel slot | Fuel Goes Here 1.2.0 | 0.1.0 |
| Paired doors (and optionally fence gates and trapdoors) open together | Double Doors 7.5 (and its library, Collective) | 0.2.0 |
| Pick-up receipts and food snapshots for Evil Eye Client | Pick Up Notifier and AppleSkin server halves | 0.3.0 |
| Raised attribute caps | AttributeFix 21.1.3 (and Bookshelf, Prickle) | 0.4.0 |
| Pet rules: shoulder pets, following, portals, injured pets | Companion 6.3.0 (and Kiwi) | 0.4.0 |
| Whole-tree felling and fast leaf decay | FallingTree 1.21.1.11 | 0.4.0 |
| Flat bedrock in new chunks | Flat Bedrock 87.0.0 | 0.4.0 |
| Half-speed days | Hourglass 1.3.0.0 | 0.4.0 |
| Slow Falling floats only after a real drop (stairs behave normally) | Evil Eye request (Everlasting Abilities slow falling) | 0.6.1 |
| Experience orb clumping | Clumps 19.0.0.1 | 0.4.0 |
| Despawn rules for mobs that picked things up, spawner mobs and endermen | Let Me Despawn 1.26.10.2 (and Almanac) | 0.4.0 |
| Cosmetic armour storage, sync and death rules; one equipment menu with armour, cosmetic armour and both curio layers | Cosmetic Armor Reworked 1.21.1-v1 | 0.7.0 |

Exact behaviour, settings and boundaries: [FEATURES.md](FEATURES.md). Upstream evidence and
deliberate differences: [docs/upstream-contracts.md](docs/upstream-contracts.md).

## Build

```
./gradlew test build verifyReleaseJar      # fast gate
./gradlew runGameTestServer                # GameTests (a few minutes; headless)
```

The release jar is `build/libs/evileye_tweaks-1.21.1-neoforge-<version>.jar`. GameTests, their
structures and test-only recipes live in `src/gameTest/` and never reach the release jar
(`verifyReleaseJar` enforces it).

## Configuration

`config/evileye_tweaks-common.toml` (one section per feature). Defaults match the upstream mods'
defaults; see FEATURES.md.

## Release

Version lives only in `gradle.properties` (`mod_version`). Pushes run hosted CI. Releases go through
the canonical `release.yml` after owner authorization; see the workspace README.
