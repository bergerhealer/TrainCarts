package com.bergerkiller.bukkit.tc.events.surface;

import com.bergerkiller.bukkit.tc.attachments.surface.CollisionSurface;
import com.bergerkiller.bukkit.tc.controller.MinecartGroup;
import com.bergerkiller.bukkit.tc.events.GroupEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;

/**
 * Fired when a player stops standing on a train collision surface.
 */
public class GroupSurfacePlayerRemoveEvent extends GroupEvent {
    private static final HandlerList handlers = new HandlerList();
    private final Player player;
    private final CollisionSurface surface;

    /**
     * Initializes a new group surface player remove event.
     *
     * @param group Group whose surface the player stopped standing on
     * @param player Player involved
     * @param surface Surface the player stopped standing on
     */
    public GroupSurfacePlayerRemoveEvent(MinecartGroup group, Player player, CollisionSurface surface) {
        super(group);
        this.player = player;
        this.surface = surface;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }

    /**
     * Gets the player that stopped standing on the group's surface.
     *
     * @return player
     */
    public Player getPlayer() {
        return player;
    }

    /**
     * Gets the surface the player stopped standing on.
     *
     * @return collision surface
     */
    public CollisionSurface getSurface() {
        return surface;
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
