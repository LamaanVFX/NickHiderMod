# Nick Hider — OneClient / Ornithe 1.8.9

Client-side name and skin privacy controls for OneClient's Minecraft 1.8.9 Ornithe profile. Settings use OneConfig v1.

## Name rendering

- Chat is rewritten once at the legacy ChatGui.addMessage(Text, int) entry point, traversing 1.8.9 Text/LiteralText siblings and translatable arguments.
- Vanilla tab rows are rewritten after PlayerTabOverlay has produced the formatted display name.
- Mellow 7.x's extended tab list is handled at ExtendedStatsTabOverlay.getDisplayValue, after Mellow has applied its nick/denick formatting. Only its player-name column is modified.
- Mellow's resolved nick-to-account-name mapping is sampled on the client tick and cached, so Nick Hider can replace both a visible nickname and Mellow's resolved real name.
- In-world player nametags are handled in RendererLivingEntity's renderName path, which is distinct from the generic EntityRenderer.renderNameTag hook. The entity display component is rewritten only during that nametag render pass.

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
- Roster refresh, Mellow nick resolution and skin lookup are driven by OneConfig's TickEvent.End. The roster and optional Mellow nick bridge are rate-limited to once per second.
- Alias regex compilation occurs only when the roster, resolved Mellow nick map, or settings change.
- Chat messages are transformed once on receipt; tab cells and nametags are rewritten only on their own targeted render paths.

## Build

The repository workflow builds with Temurin JDK 25 and Gradle 9.6.1. Mixin's legacy annotation processor generates the runtime refmap for 1.8.9 targets.
