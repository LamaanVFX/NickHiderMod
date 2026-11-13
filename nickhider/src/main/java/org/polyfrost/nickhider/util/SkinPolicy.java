package org.polyfrost.nickhider.util;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.living.player.ClientPlayerEntity;
import net.minecraft.resource.Identifier;
import org.polyfrost.nickhider.config.NickHiderConfig;

/** Centralized skin policy with no reflection or per-frame player-list scans. */
public final class SkinPolicy {
    private static final Identifier HIDDEN_SKIN = new Identifier("textures/entity/steve.png");
    private static final ThreadLocal<Boolean> BYPASS = ThreadLocal.withInitial(() -> false);
    private static final long LOCAL_SKIN_CACHE_NANOS = 1_000_000_000L;

    private static volatile Identifier localSkin;
    private static volatile long nextLocalSkinRefresh;

    private SkinPolicy() {
    }

    public static Identifier forPlayer(ClientPlayerEntity player, Identifier original) {
        if (BYPASS.get() || player == null) return original;

        Minecraft minecraft = Minecraft.getInstance();
        ClientPlayerEntity self = minecraft.player;
        boolean local = player == self || ClientAccess.isLocal(player.getUuid());
        if (local) {
            if (NickHiderConfig.useRealSkinForSelf) return original;
            return NickHiderConfig.hideSkins ? HIDDEN_SKIN : original;
        }

        if (NickHiderConfig.useOwnSkinForAll) {
            Identifier own = authenticatedSkin();
            return own != null ? own : original;
        }
        if (NickHiderConfig.hideSkins) return HIDDEN_SKIN;
        if (NickHiderConfig.hideNpcSkins && !ClientAccess.isListed(player.getUuid())) {
            return HIDDEN_SKIN;
        }
        return original;
    }

    public static Identifier forProfile(GameProfile profile, Identifier original) {
        if (BYPASS.get() || profile == null) return original;
        boolean local = ClientAccess.isLocal(profile.getId());
        if (local) {
            if (NickHiderConfig.useRealSkinForSelf) return original;
            return NickHiderConfig.hideSkins ? HIDDEN_SKIN : original;
        }

        if (NickHiderConfig.useOwnSkinForAll) {
            Identifier own = authenticatedSkin();
            return own != null ? own : original;
        }
        if (NickHiderConfig.hideSkins) return HIDDEN_SKIN;
        if (NickHiderConfig.hideNpcSkins && !ClientAccess.isListed(profile.getId())) {
            return HIDDEN_SKIN;
        }
        return original;
    }

    /**
     * Reads the authenticated account's real texture through the normal vanilla getter once
     * per second. The bypass prevents this policy hook from recursing into itself.
     */
    private static Identifier authenticatedSkin() {
        long now = System.nanoTime();
        Identifier cached = localSkin;
        if (cached != null && now < nextLocalSkinRefresh) return cached;

        synchronized (SkinPolicy.class) {
            now = System.nanoTime();
            if (localSkin != null && now < nextLocalSkinRefresh) return localSkin;

            ClientPlayerEntity player = Minecraft.getInstance().player;
            if (player == null) return localSkin;

            BYPASS.set(true);
            try {
                localSkin = player.getSkinTextureLocation();
                nextLocalSkinRefresh = now + LOCAL_SKIN_CACHE_NANOS;
                return localSkin;
            } finally {
                BYPASS.set(false);
            }
        }
    }
}
