package org.polyfrost.nickhider.util;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;

/**
 * Render-thread scope used only while Minecraft renders a living entity's overhead name.
 * It prevents Nick Hider's font hook from touching chat, menus, scoreboards, or other players.
 */
public final class NametagRewriteContext {
    private static final ThreadLocal<Entity> CURRENT = new ThreadLocal<>();

    private NametagRewriteContext() {
    }

    public static Entity enter(Entity entity) {
        Entity previous = CURRENT.get();
        if (entity == null) CURRENT.remove();
        else CURRENT.set(entity);
        return previous;
    }

    public static void restore(Entity previous) {
        if (previous == null) CURRENT.remove();
        else CURRENT.set(previous);
    }

    public static boolean isLocalPlayer() {
        Entity current = CURRENT.get();
        return current != null && current == Minecraft.getInstance().player;
    }
}
