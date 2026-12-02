package com.bergerkiller.bukkit.tc.controller.components;

import com.bergerkiller.bukkit.tc.attachments.surface.CollisionSurface;
import com.bergerkiller.bukkit.tc.controller.MinecartGroup;
import com.bergerkiller.bukkit.tc.controller.MinecartMember;
import org.bukkit.entity.Player;

/**
 * Tracks what collision surface players are currently/last on for a single cart.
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
     * Sets the current/last tracked surface for a player on this cart.
     *
     * @param player Player
     * @param surface Surface, null to clear
     */
    public void set(Player player, CollisionSurface surface) {
        if (surface == null) {
            this.clear(player);
            return;
        }

        CollisionSurface previous = this.surfaces.put(player, surface);
        if (previous != surface) {
            this.invalidateGroup();
        }
    }

    /**
     * Clears a tracked player surface from this cart tracker.
     *
     * @param player Player
     */
    public void clear(Player player) {
        if (this.surfaces.remove(player) != null) {
            this.invalidateGroup();
        }
    }

    /**
     * Clears a tracked player surface if it matches the expected surface.
     *
     * @param player Player
     * @param expectedSurface Surface expected to be tracked
     */
    public void clearIfMatches(Player player, CollisionSurface expectedSurface) {
        if (expectedSurface == null) {
            return;
        }
        if (this.surfaces.get(player) == expectedSurface) {
            this.surfaces.remove(player);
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
