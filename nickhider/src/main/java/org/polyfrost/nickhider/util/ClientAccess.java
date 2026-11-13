package org.polyfrost.nickhider.util;

import net.minecraft.client.Minecraft;
import net.minecraft.resource.Identifier;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Small reflective bridge for player-list/profile information. This keeps the mod independent
 * of minor Ornithe mapping differences while using the same runtime client objects.
 */
public final class ClientAccess {
    private ClientAccess() { }

    public static Object localPlayer() {
        try {
            return readField(Minecraft.getInstance(), "player", "thePlayer");
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static Object localSkinTexture() {
        Object player = localPlayer();
        if (player == null) return null;

        // The local PlayerListEntry retains the authenticated account's original skin texture.
        Object entry = invoke(player, "getPlayerListEntry");
        Object texture = entry == null ? null : invoke(entry, "getSkinTexture");
        if (texture != null) return texture;
        Object direct = invoke(player, "getSkinTextureLocation");
        return direct != null ? direct : invoke(player, "getSkinTexture");
    }

    /** Resolve the version-specific default skin helper without hard-coding a game package. */
    public static Identifier defaultSkinTexture(UUID uuid) {
        if (uuid == null) return null;
        String[] helpers = {
                "net.minecraft.client.util.DefaultSkinHelper",
                "net.minecraft.client.resources.DefaultPlayerSkin",
                "net.minecraft.client.util.DefaultPlayerSkin",
                "net.minecraft.client.resource.skin.DefaultPlayerSkin",
                "net.minecraft.client.resource.skin.DefaultSkinHelper"
        };
        for (String helperName : helpers) {
            try {
                Class<?> helper = Class.forName(helperName);
                for (String methodName : new String[] {"getTexture", "getDefaultSkin", "getSkinTexture", "get"}) {
                    try {
                        Method method = helper.getDeclaredMethod(methodName, UUID.class);
                        method.setAccessible(true);
                        Object result = method.invoke(null, uuid);
                        if (result instanceof Identifier) return (Identifier) result;
                    } catch (NoSuchMethodException ignored) { }
                }
            } catch (Throwable ignored) { }
        }
        // The 1.8.9 fallback is a bundled vanilla Steve skin. This guarantees Hide Skins
        // still works if a platform-specific default-skin helper cannot be found reflectively.
        return new Identifier("textures/entity/steve.png");
    }

    public static boolean isLocalPlayer(Object candidate) {
        if (candidate == null) return false;
        Object local = localPlayer();
        if (local == candidate) return true;

        UUID candidateId = uuidOf(candidate);
        UUID localId = uuidOf(local);
        if (candidateId != null && candidateId.equals(localId)) return true;

        String candidateName = nameOf(candidate);
        String localName = nameOf(local);
        return candidateName != null && localName != null && candidateName.equalsIgnoreCase(localName);
    }

    public static UUID uuidOf(Object value) {
        if (value == null) return null;
        Object id = invokeAny(value, "getUuid", "getUUID", "getUniqueId", "getId");
        if (id instanceof UUID) return (UUID) id;
        if (id instanceof String) {
            try { return UUID.fromString((String) id); } catch (IllegalArgumentException ignored) { }
        }
        Object profile = invokeAny(value, "getGameProfile", "getProfile");
        if (profile != null && profile != value) {
            Object profileId = invokeAny(profile, "getId", "getUuid", "getUUID");
            if (profileId instanceof UUID) return (UUID) profileId;
            if (profileId instanceof String) {
                try { return UUID.fromString((String) profileId); } catch (IllegalArgumentException ignored) { }
            }
        }
        return null;
    }

    public static String nameOf(Object value) {
        if (value == null) return null;
        Object profile = invokeAny(value, "getGameProfile", "getProfile");
        Object name = profile == null ? null : invokeAny(profile, "getName");
        if (name == null) name = invokeAny(value, "getName", "getEntityName");
        if (name == null) return null;
        if (!(name instanceof String)) {
            Object plain = invokeAny(name, "getString", "getFormattedString", "asString");
            if (plain != null) name = plain;
        }
        return String.valueOf(name);
    }

    /** Return the online player names and UUIDs currently known to the play handler. */
    public static List<PlayerIdentity> onlinePlayers() {
        Object local = localPlayer();
        if (local == null) return Collections.emptyList();

        Object handler = invokeAny(local, "getNetworkHandler", "getNetHandler");
        if (handler == null) {
            try { handler = readField(Minecraft.getInstance(), "networkHandler", "netHandler"); }
            catch (Throwable ignored) { }
        }

        List<PlayerIdentity> result = new ArrayList<>();
        Object list = handler == null ? null : invokeAny(handler, "getPlayerList", "getOnlinePlayers");
        if (list instanceof Collection<?>) {
            for (Object entry : (Collection<?>) list) addIdentity(result, entry, local);
        } else if (list instanceof java.util.Map<?, ?>) {
            for (Object entry : ((java.util.Map<?, ?>) list).values()) addIdentity(result, entry, local);
        }

        // Include loaded player entities too: Hypixel NPCs can be represented as fake player entities.
        try {
            Object world = readField(Minecraft.getInstance(), "world", "theWorld");
            Object worldPlayers = invokeAny(world, "getPlayers", "getPlayerEntities");
            if (worldPlayers instanceof Iterable<?>) {
                for (Object entity : (Iterable<?>) worldPlayers) {
                    String entityName = nameOf(entity);
                    UUID entityId = uuidOf(entity);
                    if (entityName != null && !entityName.isEmpty() && !contains(result, entityName)) {
                        result.add(new PlayerIdentity(entityName, entityId,
                                isLocalIdentity(entityName, entityId, local)));
                    }
                }
            }
        } catch (Throwable ignored) { }

        String ownName = nameOf(local);
        UUID ownId = uuidOf(local);
        if (ownName != null && !contains(result, ownName)) {
            result.add(new PlayerIdentity(ownName, ownId, true));
        }
        return result;
    }

    private static void addIdentity(List<PlayerIdentity> result, Object entry, Object local) {
        Object profile = invokeAny(entry, "getProfile", "getGameProfile");
        String name = profile == null ? nameOf(entry) : nameOf(profile);
        UUID id = profile == null ? uuidOf(entry) : uuidOf(profile);
        if (name != null && !name.isEmpty() && !contains(result, name)) {
            result.add(new PlayerIdentity(name, id, isLocalIdentity(name, id, local)));
        }
    }

    /**
     * Tests membership in the server's actual player list, not the broader world-player roster
     * used by name replacement. This distinction lets Hide NPC Skins target NPCs only.
     */
    public static boolean isListed(Object player) {
        if (player == null) return false;
        if (isLocalPlayer(player)) return true;

        UUID playerId = uuidOf(player);
        String playerName = nameOf(player);
        Object local = localPlayer();
        Object handler = invokeAny(local, "getNetworkHandler", "getNetHandler");
        if (handler == null) {
            try { handler = readField(Minecraft.getInstance(), "networkHandler", "netHandler"); }
            catch (Throwable ignored) { }
        }

        Object entries = handler == null ? null : invokeAny(handler, "getOnlinePlayers", "getPlayerList");
        if (entries instanceof Collection<?>) {
            for (Object entry : (Collection<?>) entries) {
                if (matchesProfile(entry, playerId, playerName)) return true;
            }
        } else if (entries instanceof java.util.Map<?, ?>) {
            for (Object entry : ((java.util.Map<?, ?>) entries).values()) {
                if (matchesProfile(entry, playerId, playerName)) return true;
            }
        }

        // A real remote player normally has a server PlayerListEntry; fake NPC entities generally do not.
        return invokeAny(player, "getPlayerListEntry", "getPlayerInfo") != null;
    }

    private static boolean matchesProfile(Object entry, UUID playerId, String playerName) {
        Object profile = invokeAny(entry, "getProfile", "getGameProfile");
        String listedName = profile == null ? nameOf(entry) : nameOf(profile);
        UUID listedId = profile == null ? uuidOf(entry) : uuidOf(profile);
        if (playerId != null && listedId != null && playerId.equals(listedId)) return true;
        return playerName != null && listedName != null && playerName.equalsIgnoreCase(listedName);
    }

    private static boolean isLocalIdentity(String name, UUID id, Object local) {
        UUID localId = uuidOf(local);
        if (id != null && localId != null) return id.equals(localId);
        String localName = nameOf(local);
        return localName != null && localName.equalsIgnoreCase(name);
    }

    private static boolean contains(List<PlayerIdentity> list, String name) {
        for (PlayerIdentity identity : list) if (identity.name.equalsIgnoreCase(name)) return true;
        return false;
    }

    private static Object invokeAny(Object target, String... names) {
        for (String name : names) {
            Object value = invoke(target, name);
            if (value != null) return value;
        }
        return null;
    }

    private static Object invoke(Object target, String name) {
        if (target == null) return null;
        Class<?> type = target.getClass();
        while (type != null) {
            for (Method method : type.getDeclaredMethods()) {
                if (!method.getName().equals(name) || method.getParameterCount() != 0) continue;
                try {
                    method.setAccessible(true);
                    return method.invoke(target);
                } catch (Throwable ignored) { }
            }
            type = type.getSuperclass();
        }
        return null;
    }

    private static Object readField(Object target, String... names) {
        if (target == null) return null;
        Class<?> type = target.getClass();
        while (type != null) {
            for (String name : names) {
                try {
                    Field field = type.getDeclaredField(name);
                    field.setAccessible(true);
                    return field.get(target);
                } catch (Throwable ignored) { }
            }
            type = type.getSuperclass();
        }
        return null;
    }

    public static final class PlayerIdentity {
        public final String name;
        public final UUID uuid;
        public final boolean local;

        private PlayerIdentity(String name, UUID uuid, boolean local) {
            this.name = name;
            this.uuid = uuid;
            this.local = local;
        }
    }
}
