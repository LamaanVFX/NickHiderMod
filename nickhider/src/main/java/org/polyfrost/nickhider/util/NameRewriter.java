package org.polyfrost.nickhider.util;

import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableText;
import org.polyfrost.nickhider.config.NickHiderConfig;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Cached name substitutions used only at the chat-component, tab-row and world-nametag hooks.
 *
 * Unlike the old global TextRenderer hook, this class is not called for every string drawn by the
 * UI. Its alias pattern is rebuilt on the local-player tick when the session roster or settings
 * change, and a chat component is rewritten once when it enters the chat log.
 */
public final class NameRewriter {
    private static final Pattern LOBBY_ID = Pattern.compile(
            "(?i)(?<![A-Za-z0-9_])(?:mini|mega|lobby|limbo)[-_ ]?\\d{1,5}[A-Z]?(?![A-Za-z0-9_])"
    );

    private static volatile AliasCache aliases = AliasCache.EMPTY;
    private static long cachedRosterGeneration = Long.MIN_VALUE;
    private static boolean cachedEnabled;
    private static boolean cachedHideNames;
    private static boolean cachedHideSelf;
    private static boolean cachedHideOthers;
    private static boolean cachedHideLobby;
    private static String cachedCustom;
    private static String cachedPrefix;
    private static String cachedSuffix;

    private NameRewriter() {
    }

    /** Called from the local player's tick, not the render loop. */
    public static void refresh() {
        ClientAccess.Snapshot roster = ClientAccess.snapshot();
        String custom = safe(NickHiderConfig.customName);
        String prefix = safe(NickHiderConfig.prefix);
        String suffix = safe(NickHiderConfig.suffix);

        boolean enabled = NickHiderConfig.enabled;
        boolean hideNames = NickHiderConfig.hideNames;
        boolean hideSelf = NickHiderConfig.hideYourName;
        boolean hideOthers = NickHiderConfig.hideOtherNames;
        boolean hideLobby = NickHiderConfig.hideHypixelLobbyId;

        if (cachedRosterGeneration == roster.generation
                && cachedEnabled == enabled
                && cachedHideNames == hideNames
                && cachedHideSelf == hideSelf
                && cachedHideOthers == hideOthers
                && cachedHideLobby == hideLobby
                && equal(cachedCustom, custom)
                && equal(cachedPrefix, prefix)
                && equal(cachedSuffix, suffix)) {
            return;
        }

        synchronized (NameRewriter.class) {
            roster = ClientAccess.snapshot();
            custom = safe(NickHiderConfig.customName);
            prefix = safe(NickHiderConfig.prefix);
            suffix = safe(NickHiderConfig.suffix);
            enabled = NickHiderConfig.enabled;
            hideNames = NickHiderConfig.hideNames;
            hideSelf = NickHiderConfig.hideYourName;
            hideOthers = NickHiderConfig.hideOtherNames;
            hideLobby = NickHiderConfig.hideHypixelLobbyId;

            if (cachedRosterGeneration == roster.generation
                    && cachedEnabled == enabled
                    && cachedHideNames == hideNames
                    && cachedHideSelf == hideSelf
                    && cachedHideOthers == hideOthers
                    && cachedHideLobby == hideLobby
                    && equal(cachedCustom, custom)
                    && equal(cachedPrefix, prefix)
                    && equal(cachedSuffix, suffix)) {
                return;
            }

            Pattern pattern = null;
            String replacement = custom.trim().isEmpty() ? "Player" : prefix + custom.trim() + suffix;

            if (enabled && hideNames && (hideSelf || hideOthers)) {
                List<String> names = new ArrayList<>();
                for (ClientAccess.PlayerIdentity player : roster.players) {
                    if (player.name == null || player.name.isEmpty()) continue;
                    if (player.local ? hideSelf : hideOthers) names.add(player.name);
                }

                names.sort(Comparator.comparingInt(String::length).reversed());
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
            }

            aliases = new AliasCache(pattern, replacement, enabled && hideLobby);
            cachedRosterGeneration = roster.generation;
            cachedEnabled = enabled;
            cachedHideNames = hideNames;
            cachedHideSelf = hideSelf;
            cachedHideOthers = hideOthers;
            cachedHideLobby = hideLobby;
            cachedCustom = custom;
            cachedPrefix = prefix;
            cachedSuffix = suffix;
        }
    }

    /**
     * Rewrites an already formatted display string while keeping team/rank prefixes and suffixes.
     * Called only for tab rows and visible world nametags.
     */
    public static String rewriteDisplayText(String input) {
        if (!NickHiderConfig.enabled || input == null || input.isEmpty()) return input;

        AliasCache current = aliases;
        String output = input;
        if (NickHiderConfig.hideNames && current.pattern != null) {
            Matcher matcher = current.pattern.matcher(output);
            if (matcher.find()) {
                String replacement = Matcher.quoteReplacement(current.replacement);
                StringBuffer result = new StringBuffer(output.length() + 16);
                do {
                    matcher.appendReplacement(result, replacement);
                } while (matcher.find());
                matcher.appendTail(result);
                output = result.toString();
            }
        }

        if (NickHiderConfig.hideHypixelLobbyId && current.hideLobbyId && mayContainLobbyId(output)) {
            Matcher matcher = LOBBY_ID.matcher(output);
            if (matcher.find()) output = matcher.replaceAll("hidden");
        }
        return output;
    }

    /**
     * Rewrites a chat message's Text tree on receipt. Literal siblings and String/Text arguments
     * inside translatable components are handled without reflection or a per-frame text hook.
     */
    public static Text rewriteComponent(Text input) {
        if (!NickHiderConfig.enabled || input == null) return input;
        if (!NickHiderConfig.hideNames && !NickHiderConfig.hideHypixelLobbyId) return input;
        return rewriteComponent(input, 0);
    }

    private static Text rewriteComponent(Text input, int depth) {
        if (input == null || depth > 64) return input;

        Text current = input;
        if (current instanceof LiteralText) {
            LiteralText literal = (LiteralText) current;
            String before = literal.getRawString();
            String after = rewriteDisplayText(before);
            if (!equal(before, after)) {
                LiteralText copy = new LiteralText(after);
                copy.setStyle(literal.getStyle());
                for (Object sibling : literal.getSiblings()) {
                    if (sibling instanceof Text) {
                        copy.append(rewriteComponent((Text) sibling, depth + 1));
                    }
                }
                return copy;
            }
        }

        if (current instanceof TranslatableText) {
            Object[] args = ((TranslatableText) current).getArgs();
            if (args != null) {
                for (int i = 0; i < args.length; i++) {
                    Object arg = args[i];
                    if (arg instanceof Text) {
                        args[i] = rewriteComponent((Text) arg, depth + 1);
                    } else if (arg instanceof String) {
                        args[i] = rewriteDisplayText((String) arg);
                    }
                }
            }
        }

        // Text.getSiblings() is mutable in 1.8.9. Replace only children that actually changed.
        List<?> rawSiblings = current.getSiblings();
        @SuppressWarnings("unchecked")
        List<Object> siblings = (List<Object>) rawSiblings;
        for (int i = 0; i < siblings.size(); i++) {
            Object sibling = siblings.get(i);
            if (sibling instanceof Text) {
                Text rewritten = rewriteComponent((Text) sibling, depth + 1);
                if (rewritten != sibling) siblings.set(i, rewritten);
            }
        }
        return current;
    }

    private static boolean mayContainLobbyId(String value) {
        return containsIgnoreCase(value, "mini")
                || containsIgnoreCase(value, "mega")
                || containsIgnoreCase(value, "lobby")
                || containsIgnoreCase(value, "limbo");
    }

    private static boolean containsIgnoreCase(String value, String token) {
        int max = value.length() - token.length();
        for (int i = 0; i <= max; i++) {
            if (value.regionMatches(true, i, token, 0, token.length())) return true;
        }
        return false;
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    private static boolean equal(String a, String b) {
        return a == b || (a != null && a.equals(b));
    }

    private static final class AliasCache {
        private static final AliasCache EMPTY = new AliasCache(null, "Player", false);
        private final Pattern pattern;
        private final String replacement;
        private final boolean hideLobbyId;

        private AliasCache(Pattern pattern, String replacement, boolean hideLobbyId) {
            this.pattern = pattern;
            this.replacement = replacement;
            this.hideLobbyId = hideLobbyId;
        }
    }
}
