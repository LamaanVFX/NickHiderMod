package org.polyfrost.nickhider.util;

import org.polyfrost.nickhider.config.NickHiderConfig;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Applies the configured aliases to strings submitted to Minecraft's shared text renderer. */
public final class NameRewriter {
    private static final Pattern LOBBY_ID = Pattern.compile(
            "(?i)(?<![A-Za-z0-9_])(?:mini|mega|lobby|limbo)[-_ ]?\\d{1,5}[A-Z]?(?![A-Za-z0-9_])"
    );
    private static volatile long lastRefresh;
    private static volatile List<ClientAccess.PlayerIdentity> cachedPlayers = new ArrayList<>();
    private static volatile AliasSnapshot cachedAliases =
            new AliasSnapshot("", null, java.util.Collections.emptyMap());

    private NameRewriter() { }

    public static String rewrite(String input) {
        if (input == null || input.isEmpty()) return input;
        String output = input;
        if (NickHiderConfig.hideNames) output = rewriteNames(output);
        if (NickHiderConfig.hideHypixelLobbyId) {
            output = LOBBY_ID.matcher(output).replaceAll("hidden");
        }
        return output;
    }

    private static String rewriteNames(String input) {
        AliasSnapshot snapshot = aliases();
        if (snapshot.pattern == null) return input;

        Matcher matcher = snapshot.pattern.matcher(input);
        StringBuffer result = new StringBuffer(input.length() + 16);
        while (matcher.find()) {
            String replacement = snapshot.aliases.get(matcher.group(1).toLowerCase(Locale.ROOT));
            matcher.appendReplacement(result,
                    Matcher.quoteReplacement(replacement == null ? matcher.group() : replacement));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    private static AliasSnapshot aliases() {
        List<ClientAccess.PlayerIdentity> currentPlayers = players();
        String custom = NickHiderConfig.customName == null ? "" : NickHiderConfig.customName.trim();
        String prefixSuffix = NickHiderConfig.prefixAndSuffix == null ? "" : NickHiderConfig.prefixAndSuffix;
        boolean hideSelf = NickHiderConfig.hideYourName;
        boolean hideOthers = NickHiderConfig.hideOtherNames;

        StringBuilder key = new StringBuilder(custom).append('|').append(prefixSuffix)
                .append('|').append(hideSelf).append('|').append(hideOthers);
        for (ClientAccess.PlayerIdentity player : currentPlayers) {
            key.append('|').append(player.local ? 'L' : 'O').append(':').append(player.name);
        }
        String fingerprint = key.toString();
        AliasSnapshot snapshot = cachedAliases;
        if (snapshot.fingerprint.equals(fingerprint)) return snapshot;

        synchronized (NameRewriter.class) {
            snapshot = cachedAliases;
            if (snapshot.fingerprint.equals(fingerprint)) return snapshot;

            Map<String, String> aliases = new LinkedHashMap<>();
            String replacement = alias();
            for (ClientAccess.PlayerIdentity player : currentPlayers) {
                boolean enabled = player.local ? hideSelf : hideOthers;
                if (enabled && player.name != null && !player.name.isEmpty()) {
                    aliases.put(player.name.toLowerCase(Locale.ROOT), replacement);
                }
            }
            if (aliases.isEmpty()) {
                cachedAliases = new AliasSnapshot(fingerprint, null, java.util.Collections.emptyMap());
                return cachedAliases;
            }

            List<String> names = new ArrayList<>(aliases.keySet());
            names.sort(Comparator.comparingInt(String::length).reversed());
            StringBuilder alternatives = new StringBuilder();
            for (String name : names) {
                if (alternatives.length() > 0) alternatives.append('|');
                alternatives.append(Pattern.quote(name));
            }
            Pattern pattern = Pattern.compile(
                    "(?i)(?:(?<![A-Za-z0-9_])|(?<=§[0-9A-FK-OR]))(" + alternatives + ")(?![A-Za-z0-9_])"
            );
            cachedAliases = new AliasSnapshot(fingerprint, pattern, aliases);
            return cachedAliases;
        }
    }

    private static final class AliasSnapshot {
        private final String fingerprint;
        private final Pattern pattern;
        private final Map<String, String> aliases;

        private AliasSnapshot(String fingerprint, Pattern pattern, Map<String, String> aliases) {
            this.fingerprint = fingerprint;
            this.pattern = pattern;
            this.aliases = aliases;
        }
    }

    private static String alias() {
        String custom = NickHiderConfig.customName;
        if (custom == null || custom.trim().isEmpty()) custom = "Player";
        custom = custom.trim();

        String prefix = "";
        String suffix = "";
        String configured = NickHiderConfig.prefixAndSuffix;
        if (configured != null && !configured.isEmpty()) {
            int separator = configured.indexOf('|');
            if (separator >= 0) {
                prefix = configured.substring(0, separator);
                suffix = configured.substring(separator + 1);
            } else {
                prefix = configured;
            }
        }
        return prefix + custom + suffix;
    }

    private static List<ClientAccess.PlayerIdentity> players() {
        long now = System.currentTimeMillis();
        List<ClientAccess.PlayerIdentity> current = cachedPlayers;
        if (now - lastRefresh < 750L) return current;
        synchronized (NameRewriter.class) {
            if (now - lastRefresh >= 750L || cachedPlayers.isEmpty()) {
                try {
                    cachedPlayers = ClientAccess.onlinePlayers();
                } catch (Throwable ignored) {
                    // A world transition must not break text rendering.
                }
                lastRefresh = now;
            }
            return cachedPlayers;
        }
    }
}
