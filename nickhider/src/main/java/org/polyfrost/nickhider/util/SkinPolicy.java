package org.polyfrost.nickhider.util;

import com.mojang.authlib.GameProfile;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.living.player.ClientPlayerEntity;
import net.minecraft.resource.Identifier;
import org.polyfrost.nickhider.config.NickHiderConfig;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;
import java.util.UUID;

/**
 * Pins one account's skin as the active skin across Badlion account switches.
 *
 * The profile identity is persisted, not the transient texture Identifier. On a new client
 * launch the selected profile is reloaded through OneConfig's legacy SkinManagerCompat API.
 * The first world entered selects the initial profile; the Other > Swap button selects a new one.
 */
public final class SkinPolicy {
    private static final Identifier HIDDEN_SKIN = new Identifier("textures/entity/steve.png");
    private static final long RETRY_NANOS = 5_000_000_000L;
    private static final Object LOCK = new Object();

    private static volatile GameProfile pinnedProfile;
    private static volatile Identifier pinnedSkin;

    private static boolean storageLoaded;
    private static boolean skinLoadInFlight;
    private static long requestGeneration;
    private static long nextRetryNanos;

    private SkinPolicy() {
    }

    /**
     * Called from the client tick. The first tick with an active player pins the current account
     * if no previous selection exists, then loads that profile's skin asynchronously.
     */
    public static void tick() {
        loadPersistedSelection();

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) return;

        if (pinnedProfile == null) {
            GameProfile session = minecraft.getSession().getProfile();
            if (session != null && session.getId() != null && session.getName() != null) {
                synchronized (LOCK) {
                    if (pinnedProfile == null) {
                        pinnedProfile = copyProfile(session);
                        savePinnedProfile(pinnedProfile);
                    }
                }
            }
        }

        requestPinnedSkinIfNeeded();
    }

    /**
     * OneConfig's clickable Swap action. The current account becomes the new active skin only
     * after its skin has successfully loaded; on failure the existing pinned skin is retained.
     */
    public static void swapToCurrentAccount() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) return;

        GameProfile session = minecraft.getSession().getProfile();
        if (session == null || session.getId() == null || session.getName() == null) return;

        final GameProfile candidate = copyProfile(session);
        final long requestId;
        synchronized (LOCK) {
            requestId = ++requestGeneration;
            skinLoadInFlight = true;
            nextRetryNanos = System.nanoTime() + RETRY_NANOS;
        }

        try {
            minecraft.getSkinManager().getOrLoad(candidate).whenComplete((skin, failure) -> {
                synchronized (LOCK) {
                    if (requestId != requestGeneration) return;
                    skinLoadInFlight = false;

                    if (failure != null || skin == null || skin.texture() == null) return;

                    pinnedProfile = candidate;
                    pinnedSkin = skin.texture();
                    nextRetryNanos = 0L;
                    savePinnedProfile(candidate);
                }
            });
        } catch (Throwable ignored) {
            synchronized (LOCK) {
                if (requestId == requestGeneration) skinLoadInFlight = false;
            }
        }
    }

    private static void requestPinnedSkinIfNeeded() {
        final GameProfile profile;
        final long requestId;

        synchronized (LOCK) {
            if (pinnedProfile == null || pinnedSkin != null || skinLoadInFlight
                    || System.nanoTime() < nextRetryNanos) {
                return;
            }
            profile = copyProfile(pinnedProfile);
            requestId = ++requestGeneration;
            skinLoadInFlight = true;
            nextRetryNanos = System.nanoTime() + RETRY_NANOS;
        }

        try {
            Minecraft.getInstance().getSkinManager().getOrLoad(profile).whenComplete((skin, failure) -> {
                synchronized (LOCK) {
                    if (requestId != requestGeneration) return;
                    skinLoadInFlight = false;

                    if (failure == null && skin != null && skin.texture() != null
                            && sameProfile(profile, pinnedProfile)) {
                        pinnedSkin = skin.texture();
                    }
                }
            });
        } catch (Throwable ignored) {
            synchronized (LOCK) {
                if (requestId == requestGeneration) skinLoadInFlight = false;
            }
        }
    }

    private static void loadPersistedSelection() {
        synchronized (LOCK) {
            if (storageLoaded) return;
            storageLoaded = true;

            Path path = selectionFile();
            if (!Files.isRegularFile(path)) return;

            Properties properties = new Properties();
            try (InputStream input = Files.newInputStream(path)) {
                properties.load(input);
                String uuid = properties.getProperty("uuid", "").trim();
                String name = properties.getProperty("name", "").trim();
                if (!uuid.isEmpty() && !name.isEmpty()) {
                    pinnedProfile = new GameProfile(UUID.fromString(uuid), name);
                }
            } catch (IOException | IllegalArgumentException ignored) {
                pinnedProfile = null;
            }
        }
    }

    private static void savePinnedProfile(GameProfile profile) {
        if (profile == null || profile.getId() == null || profile.getName() == null) return;

        Path path = selectionFile();
        Path temporary = path.resolveSibling(path.getFileName().toString() + ".tmp");
        Properties properties = new Properties();
        properties.setProperty("uuid", profile.getId().toString());
        properties.setProperty("name", profile.getName());

        try {
            Files.createDirectories(path.getParent());
            try (OutputStream output = Files.newOutputStream(temporary)) {
                properties.store(output, "Nick Hider active skin profile");
            }
            try {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ignored) {
            // The skin remains pinned for this client session even if disk persistence fails.
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException ignoredAgain) {
                // Nothing else to do.
            }
        }
    }

    private static Path selectionFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("nickhider-skin.properties");
    }

    private static GameProfile copyProfile(GameProfile profile) {
        return new GameProfile(profile.getId(), profile.getName());
    }

    private static boolean sameProfile(GameProfile left, GameProfile right) {
        return left != null && right != null
                && left.getId() != null && left.getId().equals(right.getId());
    }

    public static Identifier forPlayer(ClientPlayerEntity player, Identifier original) {
        if (!NickHiderConfig.enabled || player == null) return original;
        Minecraft minecraft = Minecraft.getInstance();
        boolean local = player == minecraft.player || ClientAccess.isLocal(player.getUuid());
        return chooseSkin(local, player.getUuid(), original);
    }

    public static Identifier forProfile(GameProfile profile, Identifier original) {
        if (!NickHiderConfig.enabled || profile == null) return original;
        return chooseSkin(ClientAccess.isLocal(profile), profile.getId(), original);
    }

    private static Identifier chooseSkin(boolean local, UUID playerId, Identifier original) {
        Identifier sharedSkin = pinnedSkin;

        if (local) {
            // Preserve the first-loaded/swapped skin rather than changing with the active account.
            if (NickHiderConfig.useRealSkinForSelf) return sharedSkin != null ? sharedSkin : original;
            return NickHiderConfig.hideSkins ? HIDDEN_SKIN : original;
        }

        if (NickHiderConfig.useOwnSkinForAll) return sharedSkin != null ? sharedSkin : original;
        if (NickHiderConfig.hideSkins) return HIDDEN_SKIN;
        if (NickHiderConfig.hideNpcSkins && !ClientAccess.isListed(playerId)) return HIDDEN_SKIN;
        return original;
    }

    /** Exposed for diagnostics and UI text if needed later. */
    public static String activeSkinProfileName() {
        GameProfile profile = pinnedProfile;
        return profile == null ? "" : profile.getName();
    }
}
