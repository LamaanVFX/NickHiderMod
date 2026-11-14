# Nick Hider — OneClient / Ornithe 1.8.9

Client-side name and skin privacy controls for OneClient's Minecraft 1.8.9 Ornithe profile. Settings use OneConfig v1.

## Name rendering

- Chat is rewritten once at the legacy ChatGui.addMessage(Text, int) entry point.
- Vanilla tab rows are rewritten after PlayerTabOverlay has produced the formatted display name.
- Mellow 7.x's extended tab list is handled at ExtendedStatsTabOverlay.getDisplayValue. Nick Hider changes only the local player's name column; enemy rows are returned untouched so Mellow's denicked real usernames stay visible.
- Local-player detection checks the live session UUID and account name, not only the delayed roster snapshot.
- In-world nametags are handled by wrapping RendererLivingEntity.renderName to establish a render scope. The TextRenderer hook rewrites only while the local player's overhead label is being drawn; all other text draws return immediately unchanged. The failing local-variable STORE injection has been removed.

## OneConfig master switch

- The root-level @MasterToggle field is the OneConfig mod-card master switch used by the RShift menu.
- Turning Nick Hider off bypasses every name and skin hook without unloading mixins.

## Skin behavior

- Use Real Skin For Self resolves the authenticated session profile through OneConfig's legacy SkinManagerCompat API and applies that texture to the local player and local tab head.
- Use Own Skin For All applies the same authenticated skin to other players only when enabled.
- Hide Skins replaces other player textures with the vanilla Steve texture.
- Hide NPC Skins replaces unlisted player/NPC textures when Hide Skins is disabled.
- With replacement options off, other players retain their original skin texture.

## Performance

- No expensive global text processing: the TextRenderer interception checks a thread-local render scope and performs no regex work for chat, menus, scoreboards, or enemy name tags.
- Roster refresh and skin lookup are driven by OneConfig's TickEvent.End. The roster refresh is rate-limited to once per second.
- Alias regex compilation occurs only when the roster or settings change.
- Chat messages are transformed once on receipt; tab cells and nametags are rewritten only on their own targeted render paths.

## Build

The repository workflow builds with Temurin JDK 25 and Gradle 9.6.1. Mixin's legacy annotation processor generates the runtime refmap for 1.8.9 targets.
