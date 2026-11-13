# Nick Hider — OneClient / Ornithe 1.8.9

Client-side name and skin privacy controls for OneClient's Minecraft 1.8.9 Ornithe profile. Settings use OneConfig v1.

## Rendering hooks

- Name replacement is applied in both OneClient text renderer paths, directly to PlayerTabOverlay profile-name drawing, and directly to the entity name-tag renderer.
- Chat is covered by the two shared TextRenderer.drawLayer paths, including Argentum/OneClient's batched text path.
- Player skins are handled in the in-world ClientPlayerEntity getter and the PlayerInfo getter used for tab-list faces.

## Performance

- No reflection, Class.forName, or reflective field/method lookup on the render path.
- The roster and online UUID set refresh at most once per second.
- The alias pattern is compiled at most once per second.
- Render calls return the original string immediately when no name matches; no string buffer is allocated for non-matching text.
- The local account's original skin texture is cached once per second and bypasses the replacement hook while it is read.

## Skin behavior

- Use Real Skin For Self leaves the currently authenticated account's actual skin texture unchanged.
- Use Own Skin For All uses that cached account skin for other player entities only.
- Hide Skins replaces other player textures with the vanilla Steve texture.
- Hide NPC Skins replaces unlisted player/NPC textures when Hide Skins is disabled.
- When replacement options are off, other players retain their original textures.

## Build

The repository workflow builds with Temurin JDK 25 and Gradle 9.6.1. Mixin's legacy annotation processor is enabled to generate the runtime refmap required for the legacy 1.8.9 targets.
