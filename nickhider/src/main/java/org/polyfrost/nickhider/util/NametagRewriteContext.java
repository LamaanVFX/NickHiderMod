package org.polyfrost.nickhider.util;

import net.minecraft.entity.Entity;

/**
 * Marks the entity whose in-world name tag is currently being rendered. This keeps the display
 * name hook scoped to the living-entity name-tag pass instead of changing unrelated UI text.
 */
public final class NametagRewriteContext {
    private static final ThreadLocal<Entity> CURRENT = new ThreadLocal<>();

    private NametagRewriteContext() {
    }

    /** Returns the previous entity so nested render calls can restore their context. */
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

    public static boolean isCurrent(Entity entity) {
        return entity != null && CURRENT.get() == entity;
    }
}
