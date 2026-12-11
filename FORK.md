# mew patch — a private fork of Create: Octo Arms

This repository is a fork of
[`SenDeliver/create-octo-arms`](https://github.com/SenDeliver/create-octo-arms), the Create addon
**Create: Octo Arms** (mod id `tentaworks`, MIT). It is maintained for one private server and is
**not** an official release.

Upstream is the place for the original mod, its issues and its support. The changes below are not
part of upstream and are not endorsed by its author.

## Base

- Upstream tag: `v2.0.0-beta.159+mc1.21.1` (commit `2d34c335`)
- Branch carrying the patch: `mew`
- Builds for Minecraft 1.21.1 / NeoForge 21.1 / Java 21

## What the mew patch changes

| Area | Change |
|---|---|
| Grab | Players may be Grabbed. `GrabRule` no longer refuses `player()` targets; a Grabbed player is treated like a light mob. |
| Follow | The held player's position is client-authoritative, so the server sends `GrabAnchorPacket` (anchor + PD gains) and the player's own client pulls itself (rigid `setPos` by default, PD when `grab.playerLeash > 0`). The server also keeps its own copy (`setPos`) and broadcasts `ClientboundTeleportEntityPacket` so watchers see the player move. |
| Pinned | `PlayerPinnedMixin` drops the held player's movement packets (`handleMovePlayer`) but still applies rotation, so he can look around and cannot walk out of the hold. |
| Escape | A held player pressing Shift is released on the next server tick. |
| Network | `GrabAnchorPacket` (8 fields, hand-written `StreamCodec`, no `composite`), registered clientbound. **The payload registrar goes 16 → 17**: mixed builds cannot join, which is intended. |
| Config | `grab.playerLeash` (0 = rigid), `grab.playerKp`, `grab.playerKd`, `grab.playerMaxSpeed`; served from the server config, no client config. |
| Compat | Superb Warfare guns (tag `#superbwarfare:gun`) stay in the wearer's own hand like TACZ guns: no Actuator carries one, Dual Wield adds nothing to its hits and Far Use lends it no entity reach. |
| Compat | FTB Ultimine: the drops and XP of a chain-mined vein are recalled to the wearer (Ultimine re-drops them at the first block). |
| Meta | Display name `Create: Octo Arms (mew patch)`, version suffix `-mew`, the `MEW PATCH` paragraph in the mod description, fork URLs, and the upstream `updateJSONURL` removed so launchers do not offer the official jar as an update. |

The client and the server must run the **same build**. Replacing only one side fails the payload
handshake (registrar 17 vs 16) instead of failing later in a hold.

## Build

```sh
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk
./gradlew build
# build/libs/octo-arms-2.0.0-beta.159-mew+mc1.21.1.jar
```

`./gradlew test` runs the unit tests, including the adapted `GrabRuleTest` (players are `LIGHT`).

## Deploying

- Put the same jar in the server `mods/` and every client `mods/`.
- When the file name changes, delete the old jar first: two files with the same modId crash the
  server at startup.
- The four `grab.player*` keys are added to `config/tentaworks-server.toml` on first start.

## Updating from upstream

Rebase `mew` onto the new upstream tag and re-apply the changes listed above; the five source files
to carry forward are `rig/Grab.java`, `rig/GrabRule.java`, `config/TentaworksConfig.java`,
`network/GrabAnchorPacket.java` (new), `client/GrabbedClient.java` (new),
`mixin/PlayerPinnedMixin.java` (new), plus the registrar bump and the `mixins.json` entry.

## Known limitations

- The anchor packet is sent every tick; many simultaneous holds cost bandwidth.
- High latency (>100 ms) still shows a little lag even with the one-tick extrapolation.
- The held player's camera is moved with the body; there is no free-look camera treatment yet.
- The PD struggle mode (`playerLeash > 0`) is kept but not tuned.
- Interaction with other mods that mix into `ServerPlayer` movement (for example Sable) is untested.

## License

MIT, as upstream. Original copyright (c) 2026 SenDeliver; see [LICENSE](LICENSE). Changes in this
fork are released under the same license.
