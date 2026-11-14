# Nick Hider — OneClient / Ornithe 1.8.9

Client-side name and skin privacy controls for OneClient's Minecraft 1.8.9 Ornithe profile. Settings use OneConfig v1.

## Name rendering

- Chat is rewritten once at the legacy ChatGui.addMessage(Text, int) entry point.
- Vanilla tab rows are rewritten after PlayerTabOverlay has produced the formatted display name.
- Mellow 7.1.3's extended tab Name column is rewritten at ExtendedStatsTabOverlay.getColumnValue, column index 2. Only strings containing the authenticated local IGN are changed. Mellow's enemy denicks are untouched.
- The local account name is matched directly from the active session. The matcher accepts Minecraft formatting codes immediately before the IGN, while preserving those formatting codes in the output.
- In-world player labels are rewritten at Entity.getDisplayName() only when the current entity is the local Minecraft player. Vanilla 1.8.9 Render.renderName obtains the overhead string from this component before formatting and drawing.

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

- No global TextRenderer mixin or renderer-context wrapper.
- The local alias regex is cached and rebuilt only when the session IGN or replacement settings change.
- Other-player aliases are compiled only when the roster or settings change.
- Chat components are transformed once on receipt; Mellow tab cells and local entity names are changed only at their specific value-producing methods.

## Build

The repository workflow builds with Temurin JDK 25 and Gradle 9.6.1. Mixin's legacy annotation processor generates the runtime refmap for 1.8.9 targets.
