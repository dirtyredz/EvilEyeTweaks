---
id: dk-f0f12b8e
type: task
created: 2026-11-05
status: todo
since: 2026-11-05
area:
priority: P2
rank: z
parent:
fixes: []
blocked_by: []
relates: []
---
# Fold the one-file network/ folder into its payload registration home


`network/` holds only `TweaksNetwork.java`, and `settings/network/` is a second "network" home with its own `SettingsNetwork`.

**Why:** two network homes and a one-file folder are navigation noise.

**Direction:** decide one rule for payload registration (see the separate registration-split item), then either move `TweaksNetwork` next to bootstrap or into a grouping that also holds settings networking. Keep `PROTOCOL_VERSION` readable from `EvilEyeTweaks.MOD_ID` users.

**Files:** `network/TweaksNetwork.java`, `settings/network/SettingsNetwork.java`.
