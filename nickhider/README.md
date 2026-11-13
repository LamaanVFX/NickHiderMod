# Nick Hider — OneClient / Ornithe 1.8.9

Client-side name and skin privacy controls for OneClient's Minecraft 1.8.9 Ornithe profile. Settings use OneConfig v1.

## Options

- Name Hiding: Hide Names, Hide Other Names, Hide Your Name, Custom Name.
- Prefix And Suffix: separate Prefix and Suffix text fields.
- Skin Hiding: Hide Skins, Hide NPC Skins, Use Own Skin For All, Use Real Skin For Self.
- Other: Hide Hypixel Lobby ID.

## Behaviour

- Names are rewritten in Minecraft's shared TextRenderer draw path. This covers chat, tab text, HUD text, scoreboard text and in-world nametags that use Minecraft's text renderer. The player's GameProfile and network identity are not changed.
- Prefix and suffix are concatenated around the replacement Custom Name.
- Use Real Skin For Self preserves the currently authenticated account's downloaded skin.
- Use Own Skin For All applies the local account's skin to other player entities only when enabled.
- Hide Skins replaces other player skins with a vanilla default skin. Hide NPC Skins additionally hides unlisted/fake-player entities when Hide Skins is off.
- NPC detection checks the server player list separately from the broader loaded-world roster used for text replacement.
- With the skin options off, other players' original skin textures are left unchanged.

## Build

The repository workflow builds with Temurin JDK 25 and Gradle 9.6.1. For a local build, use those same versions and run gradle clean build from this directory.
