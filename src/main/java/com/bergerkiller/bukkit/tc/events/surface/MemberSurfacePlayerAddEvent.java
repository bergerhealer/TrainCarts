package com.bergerkiller.bukkit.tc.events.surface;

import com.bergerkiller.bukkit.tc.attachments.surface.CollisionSurface;
import com.bergerkiller.bukkit.tc.controller.MinecartMember;
import com.bergerkiller.bukkit.tc.events.MemberEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;

/**
 * Fired when a player starts standing on a cart collision surface.
 */
public class MemberSurfacePlayerAddEvent extends MemberEvent {
    private static final HandlerList handlers = new HandlerList();
    private final Player player;
    private final CollisionSurface surface;

    /**
     * Initializes a new member surface player add event.
     *
     * @param member Member whose surface the player started standing on
     * @param player Player involved
     * @param surface Surface the player started standing on
     */
    public MemberSurfacePlayerAddEvent(MinecartMember<?> member, Player player, CollisionSurface surface) {
        super(member);
        this.player = player;
        this.surface = surface;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }

    /**
     * Gets the player that started standing on the member's surface.
     *
     * @return player
     */
    public Player getPlayer() {
        return player;
    }

    /**
     * Gets the surface the player started standing on.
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
