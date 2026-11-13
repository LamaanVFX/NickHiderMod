# Nick Hider — OneClient / Ornithe 1.8.9

Client-side name and skin privacy controls for OneClient's Minecraft 1.8.9 Ornithe profile. Settings use OneConfig v1.

## Options

- Name Hiding: Hide Names, Hide Other Names, Hide Your Name, Custom Name, Prefix And Suffix.
- Skin Hiding: Hide Skins, Hide NPC Skins, Use Own Skin For All, Use Real Skin For Self.
- Other: Hide Hypixel Lobby ID.

## Behaviour

- Names are rewritten in the shared TextRenderer draw path. This covers chat, tab text, HUD text, scoreboard text and in-world nametags that use Minecraft's text renderer. The player's GameProfile and network identity are not changed.
- Custom Name is the replacement. Prefix And Suffix accepts prefix|suffix; either side may be empty.
- Use Real Skin For Self preserves the currently authenticated account's downloaded skin.
- Use Own Skin For All deliberately applies the local account's skin to other players only when enabled.
- Hide Skins replaces other players' skins with their UUID-derived default skin. Hide NPC Skins additionally covers unlisted fake-player entities when Hide Skins is off.
- With the skin options off, other players' original skin textures are left alone.

## Build

The repository workflow builds with Temurin JDK 25 and Gradle 9.6.1. For a local build, use those same versions and run gradle clean build from this directory.
