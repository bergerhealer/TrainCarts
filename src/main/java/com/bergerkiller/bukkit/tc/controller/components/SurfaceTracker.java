package com.bergerkiller.bukkit.tc.controller.components;

import com.bergerkiller.bukkit.tc.attachments.surface.CollisionSurface;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Tracks what collision surface players are currently/last standing on.
 */
public class SurfaceTracker {
    protected final Map<Player, CollisionSurface> surfaces = new HashMap<>();

    /**
     * Gets an immutable view of all tracked player surfaces.
     *
     * @return player -> collision surface mapping
     */
    public Map<Player, CollisionSurface> asMap() {
        return Collections.unmodifiableMap(this.surfaces);
    }

    /**
     * Gets the surface currently tracked for one player.
     *
     * @param player Player
     * @return surface, or null if not tracked
     */
    public CollisionSurface get(Player player) {
        return this.surfaces.get(player);
    }

    /**
     * Gets whether no player surfaces are tracked.
     *
     * @return True if empty
     */
    public boolean isEmpty() {
        return this.surfaces.isEmpty();
    }

    /**
     * Gets an immutable collection of all players currently/last tracked on this surface tracker.
     *
     * @return tracked players
     */
    public Collection<Player> getPlayers() {
        return Collections.unmodifiableSet(this.surfaces.keySet());
    }
}
