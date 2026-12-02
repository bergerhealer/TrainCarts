package com.bergerkiller.bukkit.tc.events.surface;

import com.bergerkiller.bukkit.tc.attachments.surface.CollisionSurface;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

/**
 * Fired when a player changes the active collision surface they are standing on.
 * The old and/or new surface can be null.
 */
public class PlayerSurfaceChangeEvent extends PlayerEvent {
    private static final HandlerList handlers = new HandlerList();
    private final CollisionSurface previousSurface;
    private final CollisionSurface newSurface;

    /**
     * Initializes a new player surface change event.
     *
     * @param player Player whose active surface changed
     * @param previousSurface Previous active surface, can be null
     * @param newSurface New active surface, can be null
     */
    public PlayerSurfaceChangeEvent(Player player, CollisionSurface previousSurface, CollisionSurface newSurface) {
        super(player);
        this.previousSurface = previousSurface;
        this.newSurface = newSurface;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }

    /**
     * Gets the previous active surface the player was on.
     *
     * @return Previous surface, can be null
     */
    public CollisionSurface getPreviousSurface() {
        return previousSurface;
    }

    /**
     * Gets the new active surface the player is now on.
     *
     * @return New surface, can be null
     */
    public CollisionSurface getNewSurface() {
        return newSurface;
    }

    /**
     * Gets the Bukkit handlers for this event.
     *
     * @return handler list
     */
    @Override
    public HandlerList getHandlers() {
        return handlers;
    }
}
