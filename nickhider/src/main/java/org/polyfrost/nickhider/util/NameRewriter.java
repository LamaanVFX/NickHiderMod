package org.polyfrost.nickhider.util;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.entity.living.player.ClientPlayerEntity;
import org.polyfrost.nickhider.config.NickHiderConfig;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Nick rewriting for text that already contains player names.
 *
 * The player roster and compiled regex are rebuilt at most once per second. The draw path only
 * runs a cached Pattern matcher and returns the original String untouched when there is no match.
 */
public final class NameRewriter {
    private static final long CACHE_NANOS = 1_000_000_000L;
    private static final Pattern LOBBY_ID = Pattern.compile(
            "(?i)(?<![A-Za-z0-9_])(?:mini|mega|lobby|limbo)[-_ ]?\\d{1,5}[A-Z]?(?![A-Za-z0-9_])"
    );

    private static volatile AliasCache aliases = AliasCache.EMPTY;
    private static volatile long nextRefreshNanos;

    private NameRewriter() {
    }

    public static String rewrite(String input) {
        if (input == null || input.isEmpty()) return input;

        String output = input;
        if (NickHiderConfig.hideNames) {
            AliasCache current = aliases();
            Pattern pattern = current.pattern;
            if (pattern != null) {
                Matcher matcher = pattern.matcher(output);
                if (matcher.find()) {
                    String replacement = Matcher.quoteReplacement(current.replacement);
                    StringBuffer rewritten = new StringBuffer(output.length() + 16);
                    do {
                        matcher.appendReplacement(rewritten, replacement);
                    } while (matcher.find());
                    matcher.appendTail(rewritten);
                    output = rewritten.toString();
                }
            }
        }

        if (NickHiderConfig.hideHypixelLobbyId && mayContainLobbyId(output)) {
            Matcher matcher = LOBBY_ID.matcher(output);
            if (matcher.find()) output = matcher.replaceAll("hidden");
        }
        return output;
    }

    /** Direct replacement for player-specific hooks such as the tab list and nametags. */
    public static String rewritePlayerName(String name, boolean localPlayer) {
        if (name == null || !NickHiderConfig.hideNames) return name;
        boolean enabled = localPlayer ? NickHiderConfig.hideYourName : NickHiderConfig.hideOtherNames;
        return enabled ? replacement() : name;
    }

    public static String rewritePlayerName(String name, GameProfile profile) {
        return rewritePlayerName(name, profile != null && ClientAccess.isLocal(profile.getId()));
    }

    public static String rewriteEntityName(String text, Object entity) {
        if (entity instanceof ClientPlayerEntity) {
            ClientPlayerEntity player = (ClientPlayerEntity) entity;
            return rewritePlayerName(text, ClientAccess.isLocal(player.getUuid()));
        }
        return rewrite(text);
    }

    private static AliasCache aliases() {
        long now = System.nanoTime();
        AliasCache current = aliases;
        if (now < nextRefreshNanos) return current;

        synchronized (NameRewriter.class) {
            now = System.nanoTime();
            if (now < nextRefreshNanos) return aliases;

            if (!NickHiderConfig.hideNames ||
                    (!NickHiderConfig.hideYourName && !NickHiderConfig.hideOtherNames)) {
                aliases = AliasCache.EMPTY;
            } else {
                ClientAccess.Snapshot roster = ClientAccess.snapshot();
                List<String> names = new ArrayList<>();
                for (ClientAccess.PlayerIdentity player : roster.players) {
                    if (player.name == null || player.name.isEmpty()) continue;
                    if (player.local ? NickHiderConfig.hideYourName : NickHiderConfig.hideOtherNames) {
                        names.add(player.name);
                    }
                }

                names.sort(Comparator.comparingInt(String::length).reversed());
                Pattern pattern = null;
                if (!names.isEmpty()) {
                    StringBuilder alternatives = new StringBuilder();
                    for (String name : names) {
                        if (alternatives.length() > 0) alternatives.append('|');
                        alternatives.append(Pattern.quote(name));
                    }
                    pattern = Pattern.compile(
                            "(?i)(?<![A-Za-z0-9_])(" + alternatives + ")(?![A-Za-z0-9_])"
                    );
                }
                aliases = new AliasCache(pattern, replacement());
            }
            nextRefreshNanos = now + CACHE_NANOS;
            return aliases;
        }
    }

    private static String replacement() {
        String custom = NickHiderConfig.customName;
        if (custom == null || custom.trim().isEmpty()) custom = "Player";
        String prefix = NickHiderConfig.prefix == null ? "" : NickHiderConfig.prefix;
        String suffix = NickHiderConfig.suffix == null ? "" : NickHiderConfig.suffix;
        return prefix + custom.trim() + suffix;
    }

    private static boolean mayContainLobbyId(String value) {
        return containsIgnoreCase(value, "mini") ||
                containsIgnoreCase(value, "mega") ||
                containsIgnoreCase(value, "lobby") ||
                containsIgnoreCase(value, "limbo");
    }

    private static boolean containsIgnoreCase(String value, String token) {
        int max = value.length() - token.length();
        for (int i = 0; i <= max; i++) {
            if (value.regionMatches(true, i, token, 0, token.length())) return true;
        }
        return false;
    }

    private static final class AliasCache {
        private static final AliasCache EMPTY = new AliasCache(null, "Player");
        private final Pattern pattern;
        private final String replacement;

        private AliasCache(Pattern pattern, String replacement) {
            this.pattern = pattern;
            this.replacement = replacement;
        }
    }
}
