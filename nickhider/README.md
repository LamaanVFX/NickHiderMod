# Nick Hider — OneClient / Ornithe 1.8.9

Client-side name and skin privacy controls for OneClient's Minecraft 1.8.9 Ornithe profile. Settings use OneConfig v1.

## Name rendering

- Chat is rewritten once at the legacy ChatGui.addMessage(Text, int) entry point.
- Vanilla tab rows are rewritten after PlayerTabOverlay has produced the formatted display name.
- Mellow 7.1.3's extended tab list is handled at ExtendedStatsTabOverlay.getDisplayValue. Only a row whose PlayerInfo profile matches the authenticated session is modified. Enemy rows remain untouched so Mellow's denicked names stay visible.
- The local account name is matched directly from Minecraft's current session and does not depend on the periodically refreshed player roster.
- In-world names are rewritten at Entity.getDisplayName() while the local player's RendererLivingEntity.renderName method is active. This happens before string formatting/font rendering and does not use the global TextRenderer hook or a local-variable STORE injection.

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

- No global TextRenderer mixin.
- The local alias is cached and rebuilt only when the session IGN or replacement settings change. It does not wait for a tick event or player-list refresh.
- Other-player aliases are compiled only when the roster or settings change.
- Chat components are transformed once on receipt; Mellow tab rows and entity names are changed only at their specific value-producing methods.

## Build

The repository workflow builds with Temurin JDK 25 and Gradle 9.6.1. Mixin's legacy annotation processor generates the runtime refmap for 1.8.9 targets.
