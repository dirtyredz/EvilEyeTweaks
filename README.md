# Evil Eye Tweaks

Small server-authoritative gameplay tweaks for the Evil Eye pack, NeoForge 1.21.1 (21.1.265),
Java 21. Mod id `evileye_tweaks`, package `io.github.dirtyredz.evileyetweaks`. MIT licensed.

It replaces upstream mods with independent implementations of the behaviour the pack uses
(the upstream jars are All Rights Reserved; no code or assets were copied):

| Feature | Replaces | Since |
|---|---|---|
| Forced fuels (coal, charcoal) shift-click into the furnace fuel slot | Fuel Goes Here 1.2.0 | 0.1.0 |
| Paired doors (and optionally fence gates and trapdoors) open together | Double Doors 7.5 (and its library, Collective) | 0.2.0 |
| Pick-up receipts and food snapshots for Evil Eye Client | Pick Up Notifier and AppleSkin server halves | 0.3.0 |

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

`config/evileye_tweaks-common.toml` (furnace, door, pick-up receipt and food snapshot switches). Defaults match the upstream mods'
defaults; see FEATURES.md.

## Release

Version lives only in `gradle.properties` (`mod_version`). Pushes run hosted CI. Releases go through
the canonical `release.yml` after owner authorization; see the workspace README.
