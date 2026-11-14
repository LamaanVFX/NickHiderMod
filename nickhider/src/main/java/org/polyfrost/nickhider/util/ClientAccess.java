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
 * Immutable snapshot of the online roster plus a self-only disguise alias.
 *
 * Hypixel /nick can change the server-visible GameProfile name while the authenticated session
 * remains the real account. Mellow identifies its local tab row with Minecraft.player.getUuid(),
 * so the matching PlayerInfo profile is the reliable source for the disguised name.
 */
public final class ClientAccess {
    private static final long REFRESH_NANOS = 1_000_000_000L;

    private static volatile Snapshot snapshot = Snapshot.EMPTY;
    private static volatile UUID localAliasOwner;
    private static volatile String localDisguiseName = "";

    private static long nextRefreshNanos;
    private static long nextGeneration;

    private ClientAccess() {
    }

    /** Called every client tick; the full network roster is scanned at most once per second. */
    public static void refreshIfDue() {
        long now = System.nanoTime();
        if (now < nextRefreshNanos) return;

        synchronized (ClientAccess.class) {
            now = System.nanoTime();
            if (now < nextRefreshNanos) return;

            Minecraft minecraft = Minecraft.getInstance();
            GameProfile account = minecraft.getSession().getProfile();
            UUID sessionId = account == null ? null : account.getId();
            String sessionName = account == null ? null : account.getName();

            UUID runtimeLocalId = minecraft.player == null ? null : minecraft.player.getUuid();
            if (runtimeLocalId == null) {
                localAliasOwner = null;
                localDisguiseName = "";
            } else if (!runtimeLocalId.equals(localAliasOwner)) {
                localAliasOwner = runtimeLocalId;
                localDisguiseName = "";
            }

            List<PlayerIdentity> players = new ArrayList<>();
            Set<UUID> listedIds = new HashSet<>();
            Set<String> listedNames = new HashSet<>();

            if (sessionId != null) listedIds.add(sessionId);
            if (sessionName != null && !sessionName.isEmpty()) {
                players.add(new PlayerIdentity(sessionName, sessionId, true));
                listedNames.add(sessionName.toLowerCase(java.util.Locale.ROOT));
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

                        boolean runtimeLocal = runtimeLocalId != null && runtimeLocalId.equals(id);
                        boolean sessionLocal = sessionId != null && sessionId.equals(id);
                        boolean nameLocal = equalsName(name, sessionName);
                        boolean local = runtimeLocal || sessionLocal || nameLocal;

                        if (runtimeLocal && localAliasOwner != null) {
                            localDisguiseName = equalsName(name, sessionName) ? "" : name;
                        } else if (sessionLocal && !equalsName(name, sessionName)) {
                            localDisguiseName = name;
                        }

                        String normalized = name.toLowerCase(java.util.Locale.ROOT);
                        if (!listedNames.add(normalized)) continue;
                        players.add(new PlayerIdentity(name, id, local));
                    }
                }
            }

            snapshot = new Snapshot(players, listedIds, sessionId, sessionName, ++nextGeneration);
            nextRefreshNanos = now + REFRESH_NANOS;
        }
    }

    /**
     * Records a PlayerInfo profile only when it belongs to the live local player. This method is
     * called by Mellow's Name-column hook, giving /nick changes an immediate alias update.
     *
     * @return true only when this profile is the local player's tab entry
     */
    public static boolean observeLocalProfile(GameProfile profile) {
        if (profile == null || profile.getId() == null || profile.getName() == null) return false;

        Minecraft minecraft = Minecraft.getInstance();
        GameProfile account = minecraft.getSession().getProfile();
        UUID sessionId = account == null ? null : account.getId();
        String sessionName = account == null ? null : account.getName();
        UUID runtimeLocalId = minecraft.player == null ? null : minecraft.player.getUuid();

        boolean runtimeLocal = runtimeLocalId != null && runtimeLocalId.equals(profile.getId());
        boolean sessionLocal = sessionId != null && sessionId.equals(profile.getId());
        boolean nameLocal = equalsName(profile.getName(), sessionName);
        if (!runtimeLocal && !sessionLocal && !nameLocal) return false;

        synchronized (ClientAccess.class) {
            if (runtimeLocalId != null && !runtimeLocalId.equals(localAliasOwner)) {
                localAliasOwner = runtimeLocalId;
                localDisguiseName = "";
            }

            if (runtimeLocal || sessionLocal) {
                localDisguiseName = equalsName(profile.getName(), sessionName) ? "" : profile.getName();
            }
        }
        return true;
    }

    /** Current server-side nick for our own player, if the server has supplied a distinct name. */
    public static String localDisguiseName() {
        return localDisguiseName;
    }

    /** Read-only snapshot; render hooks do not scan the network roster. */
    public static Snapshot snapshot() {
        return snapshot;
    }

    public static boolean isLocal(UUID id) {
        if (id == null) return false;

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && id.equals(minecraft.player.getUuid())) return true;

        GameProfile account = minecraft.getSession().getProfile();
        if (account != null && id.equals(account.getId())) return true;
        return id.equals(snapshot.localId);
    }

    /** Identifies the local row using the live entity UUID first, then authenticated identity. */
    public static boolean isLocal(GameProfile profile) {
        return observeLocalProfile(profile);
    }

    public static boolean isLocalName(String name) {
        GameProfile account = Minecraft.getInstance().getSession().getProfile();
        return (account != null && equalsName(account.getName(), name))
                || equalsName(name, localDisguiseName)
                || equalsName(name, snapshot.localName);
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
