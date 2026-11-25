# Nick Hider — OneClient / Ornithe 1.8.9

Client-side name and skin privacy controls for OneClient's Minecraft 1.8.9 Ornithe profile. Settings use OneConfig v1.

## Name rendering

- Chat is rewritten once at the legacy ChatGui.addMessage(Text, int) entry point.
- Vanilla tab rows are rewritten after PlayerTabOverlay has produced the formatted display name.
- Mellow 7.1.3's extended tab Name column is rewritten at ExtendedStatsTabOverlay.getColumnValue, column index 2. Nick Hider identifies Mellow's local row using the live player UUID, captures that row's server-side profile name as the current disguise alias, and replaces it. Enemy rows and Mellow's enemy denicks remain untouched.
- The disguised self name is added to the local alias set used by chat, vanilla tab rows and nametags, alongside the authenticated account IGN. It is refreshed from the local PlayerInfo row and cleared when the local player/session identity changes.
- Hypixel `/nick` names are captured from the generated-name notice inside the nickname setup book when Minecraft opens it. The alias is persisted against the authenticated account UUID in `nickhider-hypixel-nicks.properties`, because Hypixel does not replace the authenticated session profile with the nick. Nick aliases are not learned from arbitrary player chat.
- The local account IGN, Minemen-style local `PlayerInfo` disguise alias, and captured Hypixel nick are matched as self aliases. The matcher accepts Minecraft formatting codes immediately before the name, while preserving those formatting codes in the output.
- In-world player labels are rewritten at Entity.getDisplayName() only when the current entity is the local Minecraft player.

## Name remapping

- The **Remap** category contains side-by-side **Real IGN** and **Replacement** text lists.
- Entries are paired by their row position: the first Real IGN matches the first Replacement, the second matches the second, and so on.
- Add one entry in each column for every mapping. Incomplete pairs are ignored until both fields are populated.
- Matching is case-insensitive and username-boundary aware, so a short name does not rewrite part of a longer username.
- Remapping is applied to incoming chat text, the vanilla tab list, Mellow's extended tab Name column, and in-world name-tag text. Existing Minecraft formatting codes are retained.
- Configured remaps take priority over the existing Hide Other Names replacement so the specified Real IGN remains visible.

## Skin persistence and swapping

- When the first world is entered and no skin has been selected before, Nick Hider pins that account's skin as the active skin.
- The selected skin profile UUID and name are stored in `nickhider-skin.properties` under the Fabric config directory. The skin texture itself is reloaded through OneConfig's SkinManagerCompat API after a client restart.
- Changing Badlion accounts does not replace the active skin.
- The Other tab contains an **Active Skin → Swap** button. Join a world with the account whose skin should become active, then click Swap. Nick Hider waits for that account's skin to load before replacing the previous active skin and saving the new selection.
- The pinned skin is used for the local player when Use Real Skin For Self is enabled, and for other players when Use Own Skin For All is enabled. Existing Hide Skins and Hide NPC Skins behavior is unchanged.

## OneConfig master switch

- The root-level @MasterToggle field is the OneConfig mod-card master switch used by the RShift menu.
- Turning Nick Hider off bypasses every name and skin hook without unloading mixins.

## Performance

- Skin profile loading is asynchronous and occurs once per selected profile; no network or texture loading work is performed in render callbacks.
- Chat components are transformed once on receipt; Mellow tab cells and local entity names are changed only at their specific value-producing methods.

## Build

The repository workflow builds with Temurin JDK 25 and Gradle 9.6.1. Mixin's legacy annotation processor generates the runtime refmap for 1.8.9 targets.
