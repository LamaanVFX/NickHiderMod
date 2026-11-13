# Nick Hider — OneClient / Ornithe 1.8.9

Client-side name and skin privacy controls for OneClient's Minecraft 1.8.9 Ornithe profile. Settings use OneConfig v1.

## Name rendering

- Chat is rewritten once at the legacy ChatGui.addMessage(Text, int) entry point, traversing 1.8.9 Text/LiteralText siblings and translatable arguments.
- Tab rows are rewritten at PlayerTabOverlay.getDisplayName(PlayerInfo), preserving the server's formatted rank/team prefix and suffix.
- World nametags are rewritten at EntityRenderer.renderNameTag.
- The alias pattern is rebuilt from the cached server roster only when the roster or settings change.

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

- No global TextRenderer mixin; ordinary UI text and unrelated text rendering do no Nick Hider work.
- No reflection, Class.forName, or reflective field/method lookup.
- Roster refresh and skin lookup are driven by OneConfig's TickEvent.End. The roster refresh is rate-limited to once per second.
- Alias regex compilation occurs only when the roster or settings change.
- Chat messages are transformed once on receipt, tab rows only while the tab is drawn, and nametags only when visible.

## Build

The repository workflow builds with Temurin JDK 25 and Gradle 9.6.1. Mixin's legacy annotation processor generates the runtime refmap for 1.8.9 targets.
