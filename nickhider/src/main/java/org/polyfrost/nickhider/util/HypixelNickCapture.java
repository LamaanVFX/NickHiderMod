package org.polyfrost.nickhider.util;

import com.mojang.authlib.GameProfile;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableText;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Hypixel-specific /nick capture.
 *
 * Hypixel does not replace the authenticated Minecraft session profile when a player is nicked.
 * The randomly generated name is disclosed in the nickname setup book. Capture it from the
 * book's NBTTagList when that screen opens, and also watch incoming chat for the same notice.
 * Store the alias against the authenticated account UUID so it is available after reconnects.
 */
public final class HypixelNickCapture {
    private static final Pattern GENERATED_NICK = Pattern.compile(
            "We've\\s+generated\\s+a\\s+random\\s+username\\s+for\\s+you\\s*:\\s*(?<nick>[A-Za-z0-9_]{3,16})",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern JSON_TEXT = Pattern.compile(
            "\\\"text\\\"\\s*:\\s*\\\"((?:\\\\\\\\.|[^\\\"\\\\\\\\])*)\\\""
    );
    private static final Pattern RESET_NICK = Pattern.compile(
            "(?i)(?:your\\s+)?(?:nick|nickname)\\s+(?:has\\s+been|was)\\s+(?:reset|removed)|"
                    + "you\\s+are\\s+no\\s+longer\\s+nicked|nickname\\s+cleared"
    );

    private static final Object LOCK = new Object();
    private static final Map<String, String> NICKS_BY_ACCOUNT = new HashMap<>();
    private static volatile UUID activeAccount;
    private static volatile String activeNick = "";
    private static boolean storageLoaded;

    private HypixelNickCapture() {
    }

    /** Called on client ticks; selects the persisted alias for whichever Badlion account is active. */
    public static void tick() {
        GameProfile account = currentAccount();
        if (account == null || account.getId() == null) return;

        synchronized (LOCK) {
            loadStorageOnce();
            UUID id = account.getId();
            if (!id.equals(activeAccount)) {
                activeAccount = id;
                activeNick = NICKS_BY_ACCOUNT.getOrDefault(id.toString(), "");
            }
        }
    }

    /** Called when Minecraft opens a screen. The book's pages are inspected only at screen-open time. */
    public static void captureFromScreen(Object screen) {
        if (screen == null) return;

        GameProfile account = currentAccount();
        if (account == null || account.getId() == null) return;

        tick();
        Class<?> type = screen.getClass();
        boolean bookLike = type.getName().toLowerCase(Locale.ROOT).contains("book");

        for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
            Field[] fields;
            try {
                fields = current.getDeclaredFields();
            } catch (Throwable ignored) {
                continue;
            }

            for (Field field : fields) {
                if (Modifier.isStatic(field.getModifiers()) || field.getType().isPrimitive()) continue;

                Object value;
                try {
                    field.setAccessible(true);
                    value = field.get(screen);
                } catch (Throwable ignored) {
                    continue;
                }
                if (value == null) continue;

                String fieldName = field.getName().toLowerCase(Locale.ROOT);
                String valueType = value.getClass().getName().toLowerCase(Locale.ROOT);
                boolean pageCandidate = bookLike
                        || fieldName.contains("book")
                        || fieldName.contains("page")
                        || valueType.contains("nbttaglist");

                if (!pageCandidate) continue;
                inspectBookValue(value);
                if (!activeNick.isEmpty()) return;
            }
        }
    }

    /**
     * Captures the Hypixel setup notice from server chat as a secondary path. The raw component is
     * inspected before Nick Hider rewrites it, so the captured name is available immediately.
     */
    public static void observeChat(Text message) {
        if (message == null) return;
        tick();
        StringBuilder text = new StringBuilder(128);
        appendText(message, text, 0);
        processNotice(text.toString());
    }

    public static String currentNick() {
        return activeNick;
    }

    private static void inspectBookValue(Object value) {
        if (value == null) return;

        if (value instanceof CharSequence) {
            processNotice(value.toString());
            return;
        }

        // NBTTagList.toString() includes its serialized NBTTagString page contents.
        try {
            processNotice(value.toString());
        } catch (Throwable ignored) {
        }

        Class<?> type = value.getClass();
        Method countMethod = findNoArgIntMethod(type, "tagCount", "size");
        Method pageMethod = findIntStringMethod(type, "getStringTagAt");
        if (countMethod != null && pageMethod != null) {
            try {
                countMethod.setAccessible(true);
                pageMethod.setAccessible(true);
                int count = ((Number) countMethod.invoke(value)).intValue();
                for (int i = 0; i < Math.min(count, 64); i++) {
                    Object page = pageMethod.invoke(value, i);
                    if (page != null) processNotice(page.toString());
                    if (!activeNick.isEmpty()) return;
                }
            } catch (Throwable ignored) {
                // The serialized NBTTagList string above remains a fallback.
            }
        }
    }

    private static Method findNoArgIntMethod(Class<?> type, String... preferredNames) {
        for (String name : preferredNames) {
            for (Class<?> current = type; current != null; current = current.getSuperclass()) {
                try {
                    Method method = current.getDeclaredMethod(name);
                    if (method.getParameterCount() == 0 && method.getReturnType() == int.class) return method;
                } catch (NoSuchMethodException ignored) {
                }
            }
        }
        return null;
    }

    private static Method findIntStringMethod(Class<?> type, String preferredName) {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            try {
                Method method = current.getDeclaredMethod(preferredName, int.class);
                if (method.getReturnType() == String.class) return method;
            } catch (NoSuchMethodException ignored) {
            }
        }
        return null;
    }

    private static void appendText(Text text, StringBuilder out, int depth) {
        if (text == null || depth > 64) return;

        if (text instanceof LiteralText) {
            out.append(((LiteralText) text).getRawString()).append(' ');
        } else if (text instanceof TranslatableText) {
            Object[] args = ((TranslatableText) text).getArgs();
            if (args != null) {
                for (Object arg : args) {
                    if (arg instanceof Text) appendText((Text) arg, out, depth + 1);
                    else if (arg instanceof String) out.append(arg).append(' ');
                }
            }
        }

        for (Object sibling : text.getSiblings()) {
            if (sibling instanceof Text) appendText((Text) sibling, out, depth + 1);
        }
    }

    private static void processNotice(String raw) {
        if (raw == null || raw.isEmpty()) return;

        String normalized = raw
                .replace("\\\"", "\"")
                .replace("\\n", " ")
                .replace("\\r", " ")
                .replace("\\t", " ")
                .replaceAll("(?i)\\\\u00a7", "§")
                .replaceAll("(?i)§[0-9A-FK-OR]", " ");

        // Book pages are JSON chat components. Their visible text may be split over several
        // sibling components, so flatten every JSON "text" value before applying the notice regex.
        StringBuilder flattened = new StringBuilder(normalized);
        Matcher jsonText = JSON_TEXT.matcher(raw);
        while (jsonText.find()) {
            flattened.append(' ').append(unescapeJson(jsonText.group(1)));
        }
        normalized = flattened.toString().replaceAll("(?i)§[0-9A-FK-OR]", " ");

        Matcher reset = RESET_NICK.matcher(normalized);
        if (reset.find()) {
            clearCurrentNick();
            return;
        }

        Matcher matcher = GENERATED_NICK.matcher(normalized);
        if (!matcher.find()) return;

        String nick = matcher.group("nick").trim();
        if (nick.isEmpty()) return;

        GameProfile account = currentAccount();
        if (account == null || account.getId() == null || account.getName() == null) return;
        if (nick.equalsIgnoreCase(account.getName())) {
            clearCurrentNick();
            return;
        }

        saveCurrentNick(account.getId(), nick);
    }

    private static String unescapeJson(String value) {
        return value
                .replace("\\\"", "\"")
                .replace("\\\\", "\\")
                .replace("\\n", " ")
                .replace("\\r", " ")
                .replace("\\t", " ")
                .replaceAll("(?i)\\\\u00a7", "§");
    }

    private static void saveCurrentNick(UUID accountId, String nick) {
        synchronized (LOCK) {
            loadStorageOnce();
            String key = accountId.toString();
            NICKS_BY_ACCOUNT.put(key, nick);
            activeAccount = accountId;
            activeNick = nick;
            persistStorage();
        }
    }

    private static void clearCurrentNick() {
        GameProfile account = currentAccount();
        if (account == null || account.getId() == null) return;

        synchronized (LOCK) {
            loadStorageOnce();
            NICKS_BY_ACCOUNT.remove(account.getId().toString());
            activeAccount = account.getId();
            activeNick = "";
            persistStorage();
        }
    }

    private static void loadStorageOnce() {
        if (storageLoaded) return;
        storageLoaded = true;

        Path file = storageFile();
        if (!Files.isRegularFile(file)) return;

        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(file)) {
            properties.load(input);
            for (String key : properties.stringPropertyNames()) {
                String value = properties.getProperty(key, "").trim();
                if (isUuid(key) && isValidNick(value)) NICKS_BY_ACCOUNT.put(key, value);
            }
        } catch (IOException ignored) {
            NICKS_BY_ACCOUNT.clear();
        }
    }

    private static void persistStorage() {
        Path file = storageFile();
        Path temporary = file.resolveSibling(file.getFileName().toString() + ".tmp");
        Properties properties = new Properties();
        NICKS_BY_ACCOUNT.forEach(properties::setProperty);

        try {
            Files.createDirectories(file.getParent());
            try (OutputStream output = Files.newOutputStream(temporary)) {
                properties.store(output, "Nick Hider Hypixel self nick aliases by account UUID");
            }
            try {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ignored) {
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException ignoredAgain) {
            }
        }
    }

    private static Path storageFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("nickhider-hypixel-nicks.properties");
    }

    private static boolean isUuid(String value) {
        try {
            UUID.fromString(value);
            return true;
        } catch (IllegalArgumentException ignored) {
            return false;
        }
    }

    private static boolean isValidNick(String nick) {
        return nick != null && nick.matches("[A-Za-z0-9_]{3,16}");
    }

    private static GameProfile currentAccount() {
        try {
            return Minecraft.getInstance().getSession().getProfile();
        } catch (Throwable ignored) {
            return null;
        }
    }
}
