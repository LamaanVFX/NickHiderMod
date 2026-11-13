package org.polyfrost.nickhider.util;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.living.player.ClientPlayerEntity;
import net.minecraft.resource.Identifier;
import org.polyfrost.nickhider.config.NickHiderConfig;

import java.util.UUID;

/**
 * Skin policy shared by the in-world player getter and the tab-list PlayerInfo skin getter.
 *
 * The authenticated account skin is resolved from the session GameProfile through OneConfig's
 * 1.8.9 SkinManagerCompat API. It is not inferred from the already-overridden player renderer.
 */
public final class SkinPolicy {
    private static final Identifier HIDDEN_SKIN = new Identifier("textures/entity/steve.png");
    private static final long RETRY_NANOS = 5_000_000_000L;

    private static volatile Identifier accountSkin;
    private static volatile UUID requestedProfile;
    private static volatile long nextRequestNanos;
    private static volatile boolean requestInFlight;

    private SkinPolicy() {
    }

    /** Called from the local player tick. Starts one async session-skin request, never a render hook. */
    public static void tick() {
        if (!NickHiderConfig.enabled
                || (!NickHiderConfig.useRealSkinForSelf && !NickHiderConfig.useOwnSkinForAll)) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        GameProfile profile = minecraft.getSession().getProfile();
        if (profile == null || profile.getId() == null) return;

        UUID id = profile.getId();
        if (!id.equals(requestedProfile)) {
            synchronized (SkinPolicy.class) {
                if (!id.equals(requestedProfile)) {
                    requestedProfile = id;
                    accountSkin = null;
                    nextRequestNanos = 0L;
                    requestInFlight = false;
                }
            }
        }

        if (accountSkin != null || requestInFlight || System.nanoTime() < nextRequestNanos) return;

        synchronized (SkinPolicy.class) {
            if (accountSkin != null || requestInFlight || System.nanoTime() < nextRequestNanos) return;
            requestInFlight = true;
            nextRequestNanos = System.nanoTime() + RETRY_NANOS;
        }

        try {
            // OneConfig injects this legacy compatibility method into the 1.8.9 SkinManager.
            minecraft.getSkinManager().getOrLoad(profile).whenComplete((skin, failure) -> {
                if (!id.equals(requestedProfile)) return;
                requestInFlight = false;
                if (failure == null && skin != null) {
                    Identifier texture = skin.texture();
                    if (texture != null) accountSkin = texture;
                }
            });
        } catch (Throwable ignored) {
            requestInFlight = false;
        }
    }

    public static Identifier forPlayer(ClientPlayerEntity player, Identifier original) {
        if (!NickHiderConfig.enabled || player == null) return original;
        boolean local = ClientAccess.isLocal(player.getUuid());
        return chooseSkin(local, player.getUuid(), original);
    }

    public static Identifier forProfile(GameProfile profile, Identifier original) {
        if (!NickHiderConfig.enabled || profile == null) return original;
        return chooseSkin(ClientAccess.isLocal(profile.getId()), profile.getId(), original);
    }

    private static Identifier chooseSkin(boolean local, UUID playerId, Identifier original) {
        Identifier ownSkin = accountSkin;

        if (local) {
            // Do not substitute Steve for the logged-in account when its real-skin option is on.
            if (NickHiderConfig.useRealSkinForSelf) return ownSkin != null ? ownSkin : original;
            return NickHiderConfig.hideSkins ? HIDDEN_SKIN : original;
        }

        if (NickHiderConfig.useOwnSkinForAll) return ownSkin != null ? ownSkin : original;
        if (NickHiderConfig.hideSkins) return HIDDEN_SKIN;
        if (NickHiderConfig.hideNpcSkins && !ClientAccess.isListed(playerId)) return HIDDEN_SKIN;
        return original;
    }
}
