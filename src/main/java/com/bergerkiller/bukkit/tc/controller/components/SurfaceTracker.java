package com.bergerkiller.bukkit.tc.controller.components;

import com.bergerkiller.bukkit.tc.attachments.surface.CollisionSurface;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Tracks what collision surface entities are currently/last standing on.
 */
public class SurfaceTracker {
    protected final Map<Entity, CollisionSurface> surfaces = new HashMap<>();

    /**
     * Gets an immutable view of all tracked entity surfaces.
     *
     * @return entity -> collision surface mapping
     */
    public Map<Entity, CollisionSurface> asMap() {
        return Collections.unmodifiableMap(this.surfaces);
    }

    /**
     * Gets the surface currently tracked for one entity.
     *
     * @param entity Entity
     * @return surface, or null if not tracked
     */
    public CollisionSurface get(Entity entity) {
        return this.surfaces.get(entity);
    }

    /**
     * Gets whether no entity surfaces are tracked.
     *
     * @return True if empty
     */
    public boolean isEmpty() {
        return this.surfaces.isEmpty();
    }

    /**
     * Gets an immutable collection of all entities currently/last tracked on this surface tracker.
     *
     * @return tracked entities
     */
    public Collection<Entity> getEntities() {
        return Collections.unmodifiableSet(this.surfaces.keySet());
    }

    /**
     * Gets an immutable collection of all players currently/last tracked on this surface tracker.
     *
     * @return tracked players
     */
    public Collection<Player> getPlayers() {
        List<Player> players = new ArrayList<>();
        for (Entity entity : this.surfaces.keySet()) {
            if (entity instanceof Player) {
                players.add((Player) entity);
            }
        }
        return Collections.unmodifiableList(players);
    }
}
