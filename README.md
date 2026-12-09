# Nick Hider

A lightweight, client-side name and skin privacy mod for **OneClient / Minecraft 1.8.9 (Ornithe)**.

**Version:** 1.0.15 · **Author:** TenshiKiller

## Features

- Hide your name, other players' names, or both.
- Set a custom replacement name (maximum 16 characters), with optional prefix and suffix.
- Name hiding in chat, the vanilla tab list, your nametag, Mellow's extended tab Name column, titles/subtitles and the sidebar scoreboard.
- Scoreboard width follows the displayed replacement names.
- Recognizes your own server-side disguise and Hypixel nick; Hypixel nick capture uses the nickname setup book rather than arbitrary chat.
- Hide player/NPC skins, use your pinned skin for all players, or retain it for yourself.
- Keeps the first selected account skin across account switches and restarts.
- OneConfig master switch and individual privacy settings.

All visual changes are client-side. The mod does not change your server-side identity.

## Requirements

- Minecraft 1.8.9 with Ornithe / OneClient
- Java 25 or newer
- Fabric Loader 0.19.5 or newer
- OneConfig v1 1.6.0 or newer
- Fabric Language Kotlin 1.14.1 or newer
- Compose Multiplatform 1.0.6 or newer

## Installation

Place the compiled mod JAR in the client's mods folder and launch the game. Open OneConfig (RShift by default) and select Nick Hider to configure privacy settings.

## Build from source

The Gradle project is in [nickhider/](nickhider/). Use Temurin JDK 25 and Gradle 9.6.1:

```sh
cd nickhider
gradle --no-daemon clean build
```

The distributable JAR is generated in `nickhider/build/libs/`. The GitHub Actions workflow builds and checks the mod's mixin metadata.

## Configuration

The mod stores its pinned skin profile and captured Hypixel nick aliases in the Fabric configuration directory. Skin loading is asynchronous; nickname matching uses cached patterns.
