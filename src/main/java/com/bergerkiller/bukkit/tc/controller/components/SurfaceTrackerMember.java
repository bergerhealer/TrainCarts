package com.bergerkiller.bukkit.tc.controller.components;

import com.bergerkiller.bukkit.tc.attachments.surface.CollisionSurface;
import com.bergerkiller.bukkit.tc.controller.MinecartGroup;
import com.bergerkiller.bukkit.tc.controller.MinecartMember;
import org.bukkit.entity.Entity;

/**
 * Tracks what collision surface entities are currently/last on for a single cart.
 */
public class SurfaceTrackerMember extends SurfaceTracker {
    private final MinecartMember<?> owner;

    public SurfaceTrackerMember(MinecartMember<?> owner) {
        this.owner = owner;
    }

    /**
     * Gets the MinecartMember this tracker belongs to.
     *
     * @return owner member
     */
    public MinecartMember<?> getOwner() {
        return this.owner;
    }

    /**
     * Sets the current/last tracked surface for an entity on this cart.
     *
     * @param entity Entity
     * @param surface Surface, null to clear
     */
    public void set(Entity entity, CollisionSurface surface) {
        if (surface == null) {
            this.clear(entity);
            return;
        }

        CollisionSurface previous = this.surfaces.put(entity, surface);
        if (previous != surface) {
            this.invalidateGroup();
        }
    }

    /**
     * Clears a tracked entity surface from this cart tracker.
     *
     * @param entity Entity
     */
    public void clear(Entity entity) {
        if (this.surfaces.remove(entity) != null) {
            this.invalidateGroup();
        }
    }

    /**
     * Clears a tracked entity surface if it matches the expected surface.
     *
     * @param entity Entity
     * @param expectedSurface Surface expected to be tracked
     */
    public void clearIfMatches(Entity entity, CollisionSurface expectedSurface) {
        if (expectedSurface == null) {
            return;
        }
        if (this.surfaces.get(entity) == expectedSurface) {
            this.surfaces.remove(entity);
            this.invalidateGroup();
        }
    }

    private void invalidateGroup() {
        if (this.owner.isUnloaded() || !this.owner.hasInitializedGroup()) {
            return;
        }

        MinecartGroup group = this.owner.getGroup();
        if (group != null) {
            group.getSurfaces().invalidate();
        }
    }
}
