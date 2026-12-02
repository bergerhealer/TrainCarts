package com.bergerkiller.bukkit.tc.controller.components;

import com.bergerkiller.bukkit.tc.attachments.surface.CollisionSurface;
import com.bergerkiller.bukkit.tc.controller.MinecartGroup;
import com.bergerkiller.bukkit.tc.controller.MinecartMember;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Map;

/**
 * Tracks what collision surface entities are currently/last on for an entire train.
 * Data is lazily recomputed from all member trackers.
 */
public class SurfaceTrackerGroup extends SurfaceTracker {
    private final MinecartGroup owner;
    private boolean dirty = true;

    public SurfaceTrackerGroup(MinecartGroup owner) {
        this.owner = owner;
    }

    /**
     * Gets the MinecartGroup this tracker belongs to.
     *
     * @return owner group
     */
    public MinecartGroup getOwner() {
        return this.owner;
    }

    /**
     * Invalidates cached group surface tracking state.
     * The next read lazily recomputes from all members.
     */
    public void invalidate() {
        this.dirty = true;
    }

    @Override
    public Map<Entity, CollisionSurface> asMap() {
        this.recalculateIfDirty();
        return super.asMap();
    }

    @Override
    public CollisionSurface get(Entity entity) {
        this.recalculateIfDirty();
        return super.get(entity);
    }

    @Override
    public boolean isEmpty() {
        this.recalculateIfDirty();
        return super.isEmpty();
    }

    @Override
    public Collection<Entity> getEntities() {
        this.recalculateIfDirty();
        return super.getEntities();
    }

    @Override
    public Collection<Player> getPlayers() {
        this.recalculateIfDirty();
        return super.getPlayers();
    }

    private void recalculateIfDirty() {
        if (!this.dirty) {
            return;
        }

        this.surfaces.clear();
        for (MinecartMember<?> member : this.owner) {
            this.surfaces.putAll(member.getSurfaces().asMap());
        }

        this.dirty = false;
    }
}
