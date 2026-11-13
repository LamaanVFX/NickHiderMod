package org.polyfrost.nickhider.util;

import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableText;
import org.polyfrost.nickhider.config.NickHiderConfig;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Cached name substitutions used only at the chat-component, tab-row and world-nametag hooks.
 *
 * The alias pattern is rebuilt on the client tick when the session roster, Mellow's resolved
 * nick aliases, or settings change. No regex is compiled from a render callback.
 */
public final class NameRewriter {
    private static volatile AliasCache aliases = AliasCache.EMPTY;
    private static long cachedRosterGeneration = Long.MIN_VALUE;
    private static long cachedMellowGeneration = Long.MIN_VALUE;
    private static boolean cachedEnabled;
    private static boolean cachedHideNames;
    private static boolean cachedHideSelf;
    private static boolean cachedHideOthers;
    private static String cachedCustom;
    private static String cachedPrefix;
    private static String cachedSuffix;

    private NameRewriter() {
    }

    /** Called from OneConfig's tick event, not the render loop. */
    public static void refresh() {
        ClientAccess.Snapshot roster = ClientAccess.snapshot();
        MellowNickBridge.refreshIfDue(roster);
        long mellowGeneration = MellowNickBridge.generation();

        String custom = safe(NickHiderConfig.customName);
        String prefix = safe(NickHiderConfig.prefix);
        String suffix = safe(NickHiderConfig.suffix);

        boolean enabled = NickHiderConfig.enabled;
        boolean hideNames = NickHiderConfig.hideNames;
        boolean hideSelf = NickHiderConfig.hideYourName;
        boolean hideOthers = NickHiderConfig.hideOtherNames;

        if (cachedRosterGeneration == roster.generation
                && cachedMellowGeneration == mellowGeneration
                && cachedEnabled == enabled
                && cachedHideNames == hideNames
                && cachedHideSelf == hideSelf
                && cachedHideOthers == hideOthers
                && equal(cachedCustom, custom)
                && equal(cachedPrefix, prefix)
                && equal(cachedSuffix, suffix)) {
            return;
        }

        synchronized (NameRewriter.class) {
            roster = ClientAccess.snapshot();
            MellowNickBridge.refreshIfDue(roster);
            mellowGeneration = MellowNickBridge.generation();

            custom = safe(NickHiderConfig.customName);
            prefix = safe(NickHiderConfig.prefix);
            suffix = safe(NickHiderConfig.suffix);

            enabled = NickHiderConfig.enabled;
            hideNames = NickHiderConfig.hideNames;
            hideSelf = NickHiderConfig.hideYourName;
            hideOthers = NickHiderConfig.hideOtherNames;

            if (cachedRosterGeneration == roster.generation
                    && cachedMellowGeneration == mellowGeneration
                    && cachedEnabled == enabled
                    && cachedHideNames == hideNames
                    && cachedHideSelf == hideSelf
                    && cachedHideOthers == hideOthers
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

                // Mellow's extended list may display the resolved account name instead of the
                // Hypixel nickname. Keep each resolved alias subject to the original player's
                // local/other privacy switch.
                for (MellowNickBridge.ResolvedAlias alias : MellowNickBridge.aliases()) {
                    if (alias.local ? hideSelf : hideOthers) names.add(alias.name);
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

            aliases = new AliasCache(pattern, replacement);
            cachedRosterGeneration = roster.generation;
            cachedMellowGeneration = mellowGeneration;
            cachedEnabled = enabled;
            cachedHideNames = hideNames;
            cachedHideSelf = hideSelf;
            cachedHideOthers = hideOthers;
            cachedCustom = custom;
            cachedPrefix = prefix;
            cachedSuffix = suffix;
        }
    }

    /**
     * Rewrites an already formatted display string while keeping team/rank prefixes and suffixes.
     * Called only for tab rows, Mellow's custom name column, and visible world nametags.
     */
    public static String rewriteDisplayText(String input) {
        if (!NickHiderConfig.enabled || input == null || input.isEmpty() || !NickHiderConfig.hideNames) {
            return input;
        }

        AliasCache current = aliases;
        if (current.pattern == null) return input;

        Matcher matcher = current.pattern.matcher(input);
        if (!matcher.find()) return input;

        String replacement = Matcher.quoteReplacement(current.replacement);
        StringBuffer result = new StringBuffer(input.length() + 16);
        do {
            matcher.appendReplacement(result, replacement);
        } while (matcher.find());
        matcher.appendTail(result);
        return result.toString();
    }

    /**
     * Rewrites a chat message's Text tree on receipt. Literal siblings and String/Text arguments
     * inside translatable components are handled without reflection or a per-frame text hook.
     */
    public static Text rewriteComponent(Text input) {
        if (!NickHiderConfig.enabled || !NickHiderConfig.hideNames || input == null) return input;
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

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    private static boolean equal(String a, String b) {
        return a == b || (a != null && a.equals(b));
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
