package org.polyfrost.nickhider.util;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Tracks which living entity is inside Minecraft's renderName() call.
 * The scope is established by method HEAD/RETURN injections, avoiding competing WrapMethod
 * chains with Mellow's own nametag renderer mixin.
 */
public final class NametagRewriteContext {
    private static final Object NO_ENTITY = new Object();
    private static final ThreadLocal<Entity> CURRENT = new ThreadLocal<>();
    private static final ThreadLocal<Deque<Object>> PREVIOUS = new ThreadLocal<>();

    private NametagRewriteContext() {
    }

    public static void enter(Entity entity) {
        Deque<Object> stack = PREVIOUS.get();
        if (stack == null) {
            stack = new ArrayDeque<>();
            PREVIOUS.set(stack);
        }

        Entity previous = CURRENT.get();
        stack.push(previous == null ? NO_ENTITY : previous);
        if (entity == null) CURRENT.remove();
        else CURRENT.set(entity);
    }

    public static void exit() {
        Deque<Object> stack = PREVIOUS.get();
        if (stack == null || stack.isEmpty()) {
            CURRENT.remove();
            PREVIOUS.remove();
            return;
        }

        Object previous = stack.pop();
        if (previous == NO_ENTITY) CURRENT.remove();
        else CURRENT.set((Entity) previous);

        if (stack.isEmpty()) PREVIOUS.remove();
    }

    public static boolean isLocalPlayer() {
        Entity current = CURRENT.get();
        return current != null && current == Minecraft.getInstance().player;
    }
}
