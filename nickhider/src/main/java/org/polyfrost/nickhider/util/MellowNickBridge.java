package org.polyfrost.nickhider.util;

import net.fabricmc.loader.api.FabricLoader;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Optional, tick-cached integration with Mellow's nick resolver.
 *
 * Mellow can display a resolved real account name in its extended tab list instead of the
 * server-provided nickname. Those resolved names are added to Nick Hider's alias set so the
 * custom replacement still wins. Reflection is confined to this once-per-second tick refresh;
 * no render or text callback performs reflective work.
 */
public final class MellowNickBridge {
    private static final long REFRESH_NANOS = 1_000_000_000L;

    private static volatile List<ResolvedAlias> aliases = Collections.emptyList();
    private static volatile long generation;
    private static long nextRefreshNanos;

    private static boolean lookupInitialized;
    private static boolean mellowUnavailable;
    private static Field nickUtilsField;
    private static Method resolveRealNameMethod;

    private MellowNickBridge() {
    }

    public static void refreshIfDue(ClientAccess.Snapshot roster) {
        long now = System.nanoTime();
        if (now < nextRefreshNanos) return;

        synchronized (MellowNickBridge.class) {
            now = System.nanoTime();
            if (now < nextRefreshNanos) return;
            nextRefreshNanos = now + REFRESH_NANOS;

            if (!FabricLoader.getInstance().isModLoaded("mellow")) {
                publish(Collections.<ResolvedAlias>emptyList());
                mellowUnavailable = true;
                return;
            }

            if (mellowUnavailable || !initializeLookup()) return;

            try {
                Object nickUtils = nickUtilsField.get(null);
                if (nickUtils == null) {
                    // Mellow may not have completed its feature initialization yet. Retry next tick interval.
                    return;
                }

                List<ResolvedAlias> resolved = new ArrayList<>();
                Map<String, ResolvedAlias> unique = new LinkedHashMap<>();

                for (ClientAccess.PlayerIdentity player : roster.players) {
                    if (player == null || player.name == null || player.name.isEmpty()) continue;

                    String realName;
                    try {
                        Object value = resolveRealNameMethod.invoke(nickUtils, player.name);
                        realName = value instanceof String ? ((String) value).trim() : "";
                    } catch (ReflectiveOperationException ignored) {
                        continue;
                    }

                    if (realName.isEmpty() || realName.equalsIgnoreCase(player.name)) continue;

                    // Hypixel can give a nicked local player a synthetic UUID. Mellow resolves
                    // that nick to the session name, which is a stronger self-identification.
                    boolean local = player.local || (roster.localName != null
                            && realName.equalsIgnoreCase(roster.localName));

                    if (local && !player.local) {
                        put(unique, player.name, true);
                    }
                    put(unique, realName, local);
                }

                resolved.addAll(unique.values());
                publish(resolved);
            } catch (ReflectiveOperationException | SecurityException | LinkageError ignored) {
                // Optional integration: a Mellow version mismatch must not disable Nick Hider.
                publish(Collections.<ResolvedAlias>emptyList());
                mellowUnavailable = true;
            }
        }
    }

    private static boolean initializeLookup() {
        if (lookupInitialized) return nickUtilsField != null && resolveRealNameMethod != null;
        lookupInitialized = true;

        try {
            ClassLoader loader = MellowNickBridge.class.getClassLoader();
            Class<?> mellowClass = Class.forName("com.roxiun.mellow.Mellow", false, loader);
            nickUtilsField = mellowClass.getField("nickUtils");
            Class<?> nickUtilsClass = Class.forName(
                    "com.roxiun.mellow.feature.nicks.NickUtils", false, loader
            );
            resolveRealNameMethod = nickUtilsClass.getMethod("getResolvedRealNameForNick", String.class);
            return true;
        } catch (ReflectiveOperationException | LinkageError | SecurityException ignored) {
            mellowUnavailable = true;
            return false;
        }
    }

    private static void put(Map<String, ResolvedAlias> values, String name, boolean local) {
        if (name == null || name.trim().isEmpty()) return;
        String key = name.toLowerCase(Locale.ROOT);
        ResolvedAlias existing = values.get(key);
        if (existing == null || (local && !existing.local)) {
            values.put(key, new ResolvedAlias(name, local));
        }
    }

    private static void publish(List<ResolvedAlias> next) {
        List<ResolvedAlias> immutable = Collections.unmodifiableList(new ArrayList<>(next));
        if (sameAliases(aliases, immutable)) return;
        aliases = immutable;
        generation++;
    }

    private static boolean sameAliases(List<ResolvedAlias> a, List<ResolvedAlias> b) {
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) {
            ResolvedAlias left = a.get(i);
            ResolvedAlias right = b.get(i);
            if (left.local != right.local || !left.name.equalsIgnoreCase(right.name)) return false;
        }
        return true;
    }

    public static List<ResolvedAlias> aliases() {
        return aliases;
    }

    public static long generation() {
        return generation;
    }

    public static final class ResolvedAlias {
        public final String name;
        public final boolean local;

        private ResolvedAlias(String name, boolean local) {
            this.name = name;
            this.local = local;
        }
    }
}
