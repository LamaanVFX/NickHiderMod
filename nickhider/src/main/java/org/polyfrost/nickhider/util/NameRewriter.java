package org.polyfrost.nickhider.util;

import net.minecraft.client.Minecraft;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableText;
import org.polyfrost.nickhider.config.NickHiderConfig;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Name replacement for chat, vanilla tab rows, Mellow's extended tab rows and world nametags.
 *
 * The authenticated IGN and the server-provided disguise name for the actual local PlayerInfo
 * row are treated as self aliases. Enemy nick/denick names are never added to this self list.
 */
public final class NameRewriter {
    private static volatile AliasCache aliases = AliasCache.EMPTY;
    private static volatile LocalAliasCache localAlias = LocalAliasCache.EMPTY;
    private static volatile RemapCache remaps = RemapCache.EMPTY;
    private static String[] cachedRemapRealNames = new String[0];
    private static String[] cachedRemapReplacements = new String[0];
    private static long cachedRemapGeneration = Long.MIN_VALUE;
    private static long cachedRosterGeneration = Long.MIN_VALUE;
    private static boolean cachedEnabled;
    private static boolean cachedHideNames;
    private static boolean cachedHideSelf;
    private static boolean cachedHideOthers;
    private static String cachedCustom;
    private static String cachedPrefix;
    private static String cachedSuffix;

    private NameRewriter() {
    }

    /** Called from OneConfig's tick event to refresh only the other-player roster cache. */
    public static void refresh() {
        refreshRemapCache();
        ClientAccess.Snapshot roster = ClientAccess.snapshot();
        RemapCache remap = remaps;

        String custom = safe(NickHiderConfig.customName);
        String prefix = safe(NickHiderConfig.prefix);
        String suffix = safe(NickHiderConfig.suffix);

        boolean enabled = NickHiderConfig.enabled;
        boolean hideNames = NickHiderConfig.hideNames;
        boolean hideSelf = NickHiderConfig.hideYourName;
        boolean hideOthers = NickHiderConfig.hideOtherNames;

        if (cachedRosterGeneration == roster.generation
                && cachedEnabled == enabled
                && cachedHideNames == hideNames
                && cachedHideSelf == hideSelf
                && cachedHideOthers == hideOthers
                && equal(cachedCustom, custom)
                && equal(cachedPrefix, prefix)
                && equal(cachedSuffix, suffix)
                && cachedRemapGeneration == remap.generation) {
            return;
        }

        synchronized (NameRewriter.class) {
            roster = ClientAccess.snapshot();
            refreshRemapCache();
            remap = remaps;
            custom = safe(NickHiderConfig.customName);
            prefix = safe(NickHiderConfig.prefix);
            suffix = safe(NickHiderConfig.suffix);

            enabled = NickHiderConfig.enabled;
            hideNames = NickHiderConfig.hideNames;
            hideSelf = NickHiderConfig.hideYourName;
            hideOthers = NickHiderConfig.hideOtherNames;

            if (cachedRosterGeneration == roster.generation
                    && cachedEnabled == enabled
                    && cachedHideNames == hideNames
                    && cachedHideSelf == hideSelf
                    && cachedHideOthers == hideOthers
                    && equal(cachedCustom, custom)
                    && equal(cachedPrefix, prefix)
                    && equal(cachedSuffix, suffix)
                && cachedRemapGeneration == remap.generation) {
                return;
            }

            Pattern pattern = null;
            String replacement = makeReplacement(custom, prefix, suffix);

            // Other-player names are kept in a separate cache. The local disguise alias is not
            // mixed into this list, so Mellow's denicked enemy names continue to display normally.
            if (enabled && hideNames && hideOthers) {
                List<String> names = new ArrayList<>();
                for (ClientAccess.PlayerIdentity player : roster.players) {
                    if (player.name == null || player.name.isEmpty() || player.local) continue;
                    if (ClientAccess.isLocalName(player.name)) continue;
                    if (remap.protectedNames.contains(player.name.toLowerCase(Locale.ROOT))) continue;
                    names.add(player.name);
                }

                names.sort(Comparator.comparingInt(String::length).reversed());
                if (!names.isEmpty()) {
                    StringBuilder alternatives = new StringBuilder();
                    for (String name : names) {
                        if (alternatives.length() > 0) alternatives.append('|');
                        alternatives.append(Pattern.quote(name));
                    }
                    pattern = Pattern.compile(
                            "(?i)(?:(?<![A-Za-z0-9_])|(?<=\\xA7[0-9A-FK-OR]))(" + alternatives + ")(?![A-Za-z0-9_])"
                    );
                }
            }

            aliases = new AliasCache(pattern, replacement);
            cachedRosterGeneration = roster.generation;
            cachedEnabled = enabled;
            cachedHideNames = hideNames;
            cachedHideSelf = hideSelf;
            cachedHideOthers = hideOthers;
            cachedCustom = custom;
            cachedPrefix = prefix;
            cachedSuffix = suffix;
            cachedRemapGeneration = remap.generation;
        }
    }

    /**
     * Rebuilds the nick-to-IGN lookup only when either editable list changes.
     * The two OneConfig text lists are paired by index; incomplete rows are ignored.
     */
    private static void refreshRemapCache() {
        String[] realNames = copy(NickHiderConfig.remapRealNames);
        String[] replacements = copy(NickHiderConfig.remapReplacements);
        if (Arrays.equals(cachedRemapRealNames, realNames)
                && Arrays.equals(cachedRemapReplacements, replacements)) return;

        synchronized (NameRewriter.class) {
            realNames = copy(NickHiderConfig.remapRealNames);
            replacements = copy(NickHiderConfig.remapReplacements);
            if (Arrays.equals(cachedRemapRealNames, realNames)
                    && Arrays.equals(cachedRemapReplacements, replacements)) return;

            LinkedHashMap<String, String> mapping = new LinkedHashMap<>();
            Set<String> protectedNames = new HashSet<>();
            int count = Math.min(realNames.length, replacements.length);
            for (int i = 0; i < count; i++) {
                String real = safe(realNames[i]).trim();
                String replacement = safe(replacements[i]).trim();
                if (real.isEmpty() || replacement.isEmpty() || real.equalsIgnoreCase(replacement)) continue;

                String key = replacement.toLowerCase(Locale.ROOT);
                // If the same nick is configured twice, the first row wins deterministically.
                mapping.putIfAbsent(key, real);
                protectedNames.add(key);
                protectedNames.add(real.toLowerCase(Locale.ROOT));
            }

            remaps = new RemapCache(
                    Collections.unmodifiableMap(new LinkedHashMap<>(mapping)),
                    Collections.unmodifiableSet(new HashSet<>(protectedNames)),
                    remaps.generation + 1L);
            cachedRemapRealNames = realNames.clone();
            cachedRemapReplacements = replacements.clone();
        }
    }

    private static String[] copy(String[] values) {
        return values == null ? new String[0] : values.clone();
    }

    /**
     * Replaces configured nick strings with their real IGN, preserving surrounding formatting
     * codes and punctuation. Matching is case-insensitive and requires full username boundaries.
     */
    public static String rewriteRemappedText(String input) {
        if (!NickHiderConfig.enabled || input == null || input.isEmpty()) return input;

        RemapCache current = remaps;
        if (current.mapping.isEmpty()) return input;

        // Tokenize Minecraft usernames explicitly instead of relying on regex word boundaries.
        // Digits and underscores are valid username characters and stay inside the same token.
        StringBuilder output = new StringBuilder(input.length() + 16);
        StringBuilder token = new StringBuilder(16);
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);

            // Keep Minecraft's legacy formatting pairs intact and outside the username token.
            if (c == '\u00A7' && i + 1 < input.length() && isFormattingCode(input.charAt(i + 1))) {
                appendRemappedToken(output, token, current.mapping);
                output.append(c).append(input.charAt(++i));
            } else if (isUsernameCharacter(c)) {
                token.append(c);
            } else {
                appendRemappedToken(output, token, current.mapping);
                output.append(c);
            }
        }
        appendRemappedToken(output, token, current.mapping);
        return output.toString();
    }

    private static void appendRemappedToken(StringBuilder output, StringBuilder token,
                                            Map<String, String> mapping) {
        if (token.length() == 0) return;
        String value = token.toString();
        String replacement = mapping.get(value.toLowerCase(Locale.ROOT));
        output.append(replacement == null ? value : replacement);
        token.setLength(0);
    }

    private static boolean isUsernameCharacter(char c) {
        return (c >= 'A' && c <= 'Z')
                || (c >= 'a' && c <= 'z')
                || (c >= '0' && c <= '9')
                || c == '_';
    }

    private static boolean isFormattingCode(char c) {
        return "0123456789abcdefklmnor".indexOf(Character.toLowerCase(c)) >= 0;
    }

    /**
     * Rewrites either the actual session IGN or the nick supplied by the local player's
     * server-side PlayerInfo profile. The alias is cached and never sourced from enemy rows.
     */
    public static String rewriteLocalDisplayText(String input) {
        if (!NickHiderConfig.enabled || !NickHiderConfig.hideNames || !NickHiderConfig.hideYourName
                || input == null || input.isEmpty()) {
            return input;
        }

        String ownName = null;
        try {
            if (Minecraft.getInstance().getSession() != null
                    && Minecraft.getInstance().getSession().getProfile() != null) {
                ownName = Minecraft.getInstance().getSession().getProfile().getName();
            }
        } catch (Throwable ignored) {
            return input;
        }
        if (ownName == null || ownName.isEmpty()) return input;

        String disguiseName = ClientAccess.localDisguiseName();
        String hypixelNick = HypixelNickCapture.currentNick();
        if (disguiseName != null && disguiseName.equalsIgnoreCase(ownName)) disguiseName = "";
        if (hypixelNick != null && (hypixelNick.equalsIgnoreCase(ownName)
                || hypixelNick.equalsIgnoreCase(disguiseName == null ? "" : disguiseName))) {
            hypixelNick = "";
        }

        String custom = safe(NickHiderConfig.customName);
        String prefix = safe(NickHiderConfig.prefix);
        String suffix = safe(NickHiderConfig.suffix);
        LocalAliasCache current = localAlias;

        if (!current.matches(ownName, disguiseName, hypixelNick, custom, prefix, suffix)) {
            synchronized (NameRewriter.class) {
                current = localAlias;
                if (!current.matches(ownName, disguiseName, hypixelNick, custom, prefix, suffix)) {
                    List<String> localNames = new ArrayList<>(3);
                    localNames.add(ownName);
                    if (disguiseName != null && !disguiseName.isEmpty()) localNames.add(disguiseName);
                    if (hypixelNick != null && !hypixelNick.isEmpty()) localNames.add(hypixelNick);
                    localNames.sort(Comparator.comparingInt(String::length).reversed());

                    StringBuilder alternatives = new StringBuilder();
                    for (String name : localNames) {
                        if (alternatives.length() > 0) alternatives.append('|');
                        alternatives.append(Pattern.quote(name));
                    }

                    Pattern pattern = Pattern.compile(
                            "(?i)(?:(?<![A-Za-z0-9_])|(?<=\\xA7[0-9A-FK-OR]))(" + alternatives + ")(?![A-Za-z0-9_])"
                    );
                    current = new LocalAliasCache(ownName, disguiseName, hypixelNick, custom, prefix, suffix,
                            pattern, makeReplacement(custom, prefix, suffix));
                    localAlias = current;
                }
            }
        }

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

    /** Rewrites the local account/disguise first, then other-player names when enabled. */
    public static String rewriteDisplayText(String input) {
        if (!NickHiderConfig.enabled || input == null || input.isEmpty()) return input;

        // Run the existing privacy replacements first. Configured remaps are applied last so
        // the requested Real IGN remains visible even when Hide Other Names is enabled.
        if (!NickHiderConfig.hideNames) return rewriteRemappedText(input);

        String output = rewriteLocalDisplayText(input);
        if (!NickHiderConfig.hideOtherNames) return rewriteRemappedText(output);

        AliasCache current = aliases;
        if (current.pattern == null) return rewriteRemappedText(output);

        Matcher matcher = current.pattern.matcher(output);
        if (!matcher.find()) return rewriteRemappedText(output);

        String hideReplacement = Matcher.quoteReplacement(current.replacement);
        StringBuffer result = new StringBuffer(output.length() + 16);
        do {
            matcher.appendReplacement(result, hideReplacement);
        } while (matcher.find());
        matcher.appendTail(result);
        return rewriteRemappedText(result.toString());
    }

    /** Rewrites the authenticated IGN and current disguise inside our overhead name component. */
    public static Text rewriteOwnComponent(Text input) {
        if (!NickHiderConfig.enabled || input == null) return input;
        return rewriteOwnComponent(input, 0);
    }

    private static Text rewriteOwnComponent(Text input, int depth) {
        if (input == null || depth > 64) return input;

        Text current = input;
        if (current instanceof LiteralText) {
            LiteralText literal = (LiteralText) current;
            String before = literal.getRawString();
            String after = rewriteRemappedText(rewriteLocalDisplayText(before));
            if (!equal(before, after)) {
                LiteralText copy = new LiteralText(after);
                copy.setStyle(literal.getStyle());
                for (Object sibling : literal.getSiblings()) {
                    if (sibling instanceof Text) {
                        copy.append(rewriteOwnComponent((Text) sibling, depth + 1));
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
                        args[i] = rewriteOwnComponent((Text) arg, depth + 1);
                    } else if (arg instanceof String) {
                        args[i] = rewriteRemappedText(rewriteLocalDisplayText((String) arg));
                    }
                }
            }
        }

        List<?> rawSiblings = current.getSiblings();
        @SuppressWarnings("unchecked")
        List<Object> siblings = (List<Object>) rawSiblings;
        for (int i = 0; i < siblings.size(); i++) {
            Object sibling = siblings.get(i);
            if (sibling instanceof Text) {
                Text rewritten = rewriteOwnComponent((Text) sibling, depth + 1);
                if (rewritten != sibling) siblings.set(i, rewritten);
            }
        }
        return current;
    }

    /** Rewrites incoming chat components using the same local/other rules. */
    public static Text rewriteComponent(Text input) {
        if (!NickHiderConfig.enabled || input == null) return input;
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

    private static String makeReplacement(String custom, String prefix, String suffix) {
        return custom.trim().isEmpty() ? "Player" : prefix + custom.trim() + suffix;
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    private static boolean equal(String a, String b) {
        return a == b || (a != null && a.equals(b));
    }

    private static final class RemapCache {
        private static final RemapCache EMPTY = new RemapCache(
                Collections.<String, String>emptyMap(),
                Collections.<String>emptySet(), 0L);

        private final Map<String, String> mapping;
        private final Set<String> protectedNames;
        private final long generation;

        private RemapCache(Map<String, String> mapping, Set<String> protectedNames, long generation) {
            this.mapping = mapping;
            this.protectedNames = protectedNames;
            this.generation = generation;
        }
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

    private static final class LocalAliasCache {
        private static final LocalAliasCache EMPTY =
                new LocalAliasCache("", "", "", "", "", "", null, "Player");

        private final String name;
        private final String disguiseName;
        private final String hypixelNick;
        private final String custom;
        private final String prefix;
        private final String suffix;
        private final Pattern pattern;
        private final String replacement;

        private LocalAliasCache(String name, String disguiseName, String hypixelNick, String custom, String prefix,
                                String suffix, Pattern pattern, String replacement) {
            this.name = name;
            this.disguiseName = disguiseName == null ? "" : disguiseName;
            this.hypixelNick = hypixelNick == null ? "" : hypixelNick;
            this.custom = custom;
            this.prefix = prefix;
            this.suffix = suffix;
            this.pattern = pattern;
            this.replacement = replacement;
        }

        private boolean matches(String name, String disguiseName, String hypixelNick, String custom, String prefix, String suffix) {
            return equal(this.name, name)
                    && equal(this.disguiseName, disguiseName == null ? "" : disguiseName)
                    && equal(this.hypixelNick, hypixelNick == null ? "" : hypixelNick)
                    && equal(this.custom, custom)
                    && equal(this.prefix, prefix)
                    && equal(this.suffix, suffix)
                    && pattern != null;
        }
    }
}
