package org.polyfrost.nickhider.util;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.PlayerInfo;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A small immutable snapshot of the active session and server tab roster.
 *
 * Refreshes are called from the local-player tick, never from text/skin render hooks. Render
 * callbacks only read volatile snapshot fields and perform constant-time UUID/name lookups.
 */
public final class ClientAccess {
    private static final long REFRESH_NANOS = 1_000_000_000L;

    private static volatile Snapshot snapshot = Snapshot.EMPTY;
    private static long nextRefreshNanos;
    private static long nextGeneration;

    private ClientAccess() {
    }

    /** Called once per local-player tick; the actual roster scan runs at most once per second. */
    public static void refreshIfDue() {
        long now = System.nanoTime();
        if (now < nextRefreshNanos) return;

        synchronized (ClientAccess.class) {
            now = System.nanoTime();
            if (now < nextRefreshNanos) return;

            Minecraft minecraft = Minecraft.getInstance();
            GameProfile account = minecraft.getSession().getProfile();
            UUID localId = account == null ? null : account.getId();
            String localName = account == null ? null : account.getName();

            List<PlayerIdentity> players = new ArrayList<>();
            Set<UUID> listedIds = new HashSet<>();
            Set<String> listedNames = new HashSet<>();

            if (localId != null) listedIds.add(localId);
            if (localName != null && !localName.isEmpty()) {
                players.add(new PlayerIdentity(localName, localId, true));
                listedNames.add(localName.toLowerCase(java.util.Locale.ROOT));
            }

            if (minecraft.getNetworkHandler() != null) {
                Collection<PlayerInfo> online = minecraft.getNetworkHandler().getOnlinePlayers();
                if (online != null) {
                    for (PlayerInfo info : online) {
                        if (info == null) continue;
                        GameProfile profile = info.getProfile();
                        if (profile == null) continue;

                        UUID id = profile.getId();
                        String name = profile.getName();
                        if (id != null) listedIds.add(id);
                        if (name == null || name.isEmpty()) continue;

                        String normalized = name.toLowerCase(java.util.Locale.ROOT);
                        if (!listedNames.add(normalized)) continue;
                        players.add(new PlayerIdentity(name, id,
                                (localId != null && localId.equals(id)) || equalsName(name, localName)));
                    }
                }
            }

            snapshot = new Snapshot(players, listedIds, localId, localName, ++nextGeneration);
            nextRefreshNanos = now + REFRESH_NANOS;
        }
    }

    /** Read-only and allocation-free on render paths. */
    public static Snapshot snapshot() {
        return snapshot;
    }

    public static boolean isLocal(UUID id) {
        if (id == null) return false;
        GameProfile account = Minecraft.getInstance().getSession().getProfile();
        if (account != null && id.equals(account.getId())) return true;
        return id.equals(snapshot.localId);
    }

    /** UUID is preferred, but the account name handles servers that send a different profile UUID. */
    public static boolean isLocal(GameProfile profile) {
        if (profile == null) return false;
        GameProfile account = Minecraft.getInstance().getSession().getProfile();
        if (account != null) {
            if (account.getId() != null && account.getId().equals(profile.getId())) return true;
            if (equalsName(account.getName(), profile.getName())) return true;
        }
        return isLocal(profile.getId()) || isLocalName(profile.getName());
    }

    public static boolean isLocalName(String name) {
        GameProfile account = Minecraft.getInstance().getSession().getProfile();
        return (account != null && equalsName(account.getName(), name)) || equalsName(name, snapshot.localName);
    }

    private static boolean equalsName(String left, String right) {
        return left != null && right != null && left.equalsIgnoreCase(right);
    }

    public static boolean isListed(UUID id) {
        if (id == null) return false;
        return snapshot.listedIds.contains(id);
    }

    public static final class Snapshot {
        private static final Snapshot EMPTY = new Snapshot(
                Collections.<PlayerIdentity>emptyList(),
                Collections.<UUID>emptySet(),
                null,
                null,
                0L
        );

        public final List<PlayerIdentity> players;
        public final Set<UUID> listedIds;
        public final UUID localId;
        public final String localName;
        public final long generation;

        private Snapshot(List<PlayerIdentity> players, Set<UUID> listedIds, UUID localId,
                         String localName, long generation) {
            this.players = Collections.unmodifiableList(new ArrayList<>(players));
            this.listedIds = Collections.unmodifiableSet(new HashSet<>(listedIds));
            this.localId = localId;
            this.localName = localName;
            this.generation = generation;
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
