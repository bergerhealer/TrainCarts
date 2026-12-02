package com.bergerkiller.bukkit.tc.events.surface;

import com.bergerkiller.bukkit.tc.attachments.surface.CollisionSurface;
import com.bergerkiller.bukkit.tc.controller.MinecartGroup;
import com.bergerkiller.bukkit.tc.events.GroupEvent;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;

/**
 * Fired when an entity stops standing on a train collision surface.
 */
public class GroupSurfaceEntityRemoveEvent extends GroupEvent {
    private static final HandlerList handlers = new HandlerList();
    private final Entity entity;
    private final CollisionSurface surface;

    /**
     * Initializes a new group surface player remove event.
     *
     * @param group Group whose surface the entity stopped standing on
     * @param entity Entity involved
     * @param surface Surface the entity stopped standing on
     */
    public GroupSurfaceEntityRemoveEvent(MinecartGroup group, Entity entity, CollisionSurface surface) {
        super(group);
        this.entity = entity;
        this.surface = surface;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }

    /**
     * Gets the entity that stopped standing on the group's surface.
     *
     * @return entity
     */
    public Entity getEntity() {
        return entity;
    }

    /**
     * Gets the entity as a player when it is one.
     *
     * @return player, or null if not a player
     */
    public Player getPlayer() {
        return (entity instanceof Player) ? (Player) entity : null;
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
