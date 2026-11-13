package org.polyfrost.nickhider.util;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.living.player.ClientPlayerEntity;
import net.minecraft.client.network.PlayerInfo;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Cached player/session access for the 1.8.9 client.
 *
 * No reflection is used here. The previous version walked class hierarchies and invoked
 * reflective methods from text and skin rendering, adding avoidable work to hot render paths.
 */
public final class ClientAccess {
    private static final long REFRESH_NANOS = 1_000_000_000L;

    private static volatile Snapshot snapshot = Snapshot.EMPTY;
    private static volatile long nextRefreshNanos;

    private ClientAccess() {
    }

    public static Snapshot snapshot() {
        long now = System.nanoTime();
        Snapshot current = snapshot;
        if (now < nextRefreshNanos) return current;

        synchronized (ClientAccess.class) {
            now = System.nanoTime();
            if (now < nextRefreshNanos) return snapshot;

            Minecraft minecraft = Minecraft.getInstance();
            ClientPlayerEntity self = minecraft.player;
            if (self == null) {
                snapshot = Snapshot.EMPTY;
                nextRefreshNanos = now + REFRESH_NANOS;
                return snapshot;
            }

            GameProfile account = minecraft.getSession().getProfile();
            UUID localId = account.getId();
            String localName = account.getName();
            List<PlayerIdentity> names = new ArrayList<>();
            Set<UUID> listed = new HashSet<>();

            if (localId != null) {
                names.add(new PlayerIdentity(localName, localId, true));
                listed.add(localId);
            }

            // OneClient/OneConfig's own 1.8.9 compatibility path uses this direct API.
            Collection<PlayerInfo> online = minecraft.getNetworkHandler().getOnlinePlayers();
            if (online != null) {
                for (PlayerInfo info : online) {
                    if (info == null) continue;
                    GameProfile profile = info.getProfile();
                    if (profile == null) continue;
                    UUID id = profile.getId();
                    String name = profile.getName();
                    if (id != null) listed.add(id);
                    if (name == null || name.isEmpty()) continue;
                    if (localId != null && localId.equals(id)) continue;
                    names.add(new PlayerIdentity(name, id, false));
                }
            }

            snapshot = new Snapshot(names, listed, localId);
            nextRefreshNanos = now + REFRESH_NANOS;
            return snapshot;
        }
    }

    public static boolean isLocal(UUID id) {
        if (id == null) return false;
        UUID local = snapshot().localId;
        return id.equals(local);
    }

    public static boolean isListed(UUID id) {
        if (id == null) return false;
        return snapshot().listedIds.contains(id);
    }

    public static final class Snapshot {
        private static final Snapshot EMPTY =
                new Snapshot(Collections.<PlayerIdentity>emptyList(), Collections.<UUID>emptySet(), null);

        public final List<PlayerIdentity> players;
        public final Set<UUID> listedIds;
        public final UUID localId;

        private Snapshot(List<PlayerIdentity> players, Set<UUID> listedIds, UUID localId) {
            this.players = Collections.unmodifiableList(new ArrayList<>(players));
            this.listedIds = Collections.unmodifiableSet(new HashSet<>(listedIds));
            this.localId = localId;
        }
    }

    public static final class PlayerIdentity {
        public final String name;
        public final UUID uuid;
        public final boolean local;

        private PlayerIdentity(String name, UUID uuid, boolean local) {
            this.name = name;
            this.uuid = uuid;
            this.local = local;
        }
    }
}
