package com.bergerkiller.bukkit.tc.attachments.api;

import com.bergerkiller.bukkit.common.Common;
import com.bergerkiller.bukkit.common.internal.CommonBootstrap;
import com.bergerkiller.bukkit.common.internal.CommonCapabilities;
import com.bergerkiller.bukkit.common.math.OrientedBoundingBox;
import com.bergerkiller.bukkit.common.protocol.PacketListener;
import com.bergerkiller.bukkit.common.protocol.PacketType;
import com.bergerkiller.bukkit.tc.TrainCarts;
import com.bergerkiller.bukkit.tc.attachments.surface.StationaryCollisionElement;
import com.bergerkiller.bukkit.tc.attachments.surface.CollisionSurface;
import com.bergerkiller.bukkit.tc.controller.player.SpectatedFakePlayer;
import com.bergerkiller.bukkit.tc.controller.player.SpectatedFakePlayerHead;
import com.bergerkiller.bukkit.tc.controller.player.TrainCartsAttachmentViewer;
import com.bergerkiller.bukkit.tc.controller.player.pmc.PlayerMovementController;
import com.bergerkiller.bukkit.tc.controller.player.network.PlayerClientSynchronizer;
import com.bergerkiller.bukkit.tc.controller.player.network.PlayerPacketListener;
import com.bergerkiller.bukkit.common.math.Quaternion;

import com.bergerkiller.generated.net.minecraft.network.protocol.game.ServerboundPlayerInputPacketHandle;
import com.bergerkiller.mountiplex.reflection.declarations.ClassResolver;
import com.bergerkiller.mountiplex.reflection.declarations.MethodDeclaration;
import com.bergerkiller.mountiplex.reflection.util.FastMethod;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import com.bergerkiller.bukkit.common.controller.VehicleMountController;
import com.bergerkiller.bukkit.common.protocol.CommonPacket;
import com.bergerkiller.bukkit.common.utils.PacketUtil;
import com.bergerkiller.bukkit.common.utils.PlayerUtil;
import com.bergerkiller.bukkit.common.wrappers.DataWatcher;
import com.bergerkiller.generated.net.minecraft.network.protocol.PacketHandle;
import com.bergerkiller.generated.net.minecraft.network.protocol.game.ClientboundSetEntityDataPacketHandle;
import com.bergerkiller.generated.net.minecraft.network.protocol.game.ClientboundAddPlayerPacketHandle;
import com.bergerkiller.generated.net.minecraft.network.protocol.game.ClientboundAddMobPacketHandle;

import me.m56738.smoothcoasters.api.NetworkInterface;
import org.bukkit.util.Vector;

import java.util.Iterator;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Represents a Player that views train attachments. Can be used as a
 * key in a hashmap / hashset, where multiple viewer instances of the
 * same Player are considered equal.<br>
 * <br>
 * Includes optimized methods of sending (many) packets to the viewer.
 */
public interface AttachmentViewer extends TrainCarts.Provider {

    /**
     * Gets the Player this viewer is
     *
     * @return player
     */
    Player getPlayer();

    /**
     * Gets the name of this Player viewer
     *
     * @return Player name
     */
    default String getName() {
        return getPlayer().getName();
    }

    @Override
    TrainCarts getTrainCarts();

    /**
     * Gets the Vehicle Mount Controller of this viewer. This is used to
     * mount and unmount entities into one another for a player.
     *
     * @return vehicle mount controller
     */
    VehicleMountController getVehicleMountController();

    /**
     * Gets the smooth coasters network interface. This can be passed to
     * smoothcoasters API method calls to use this viewer's send methods.
     * May return null if the default network interface should be used.<br>
     * <br>
     * This network interface should <b>only</b> be used for this viewer!
     *
     * @return smooth coasters network interface
     */
    me.m56738.smoothcoasters.api.NetworkInterface getSmoothCoastersNetwork();

    /**
     * Sends a packet to this viewer
     *
     * @param packet
     */
    void send(CommonPacket packet);

    /**
     * Sends a packet to this viewer
     *
     * @param packet
     */
    void send(PacketHandle packet);

    /**
     * Sends a packet to this viewer, bypassing packet listeners like ProtocolLib
     *
     * @param packet
     */
    void sendSilent(CommonPacket packet);

    /**
     * Sends a packet to this viewer, bypassing packet listeners like ProtocolLib
     *
     * @param packet
     */
    void sendSilent(PacketHandle packet);

    /**
     * Sends an EntityLiving spawn packet with entity metadata
     *
     * @param packet
     * @param metadata
     */
    @SuppressWarnings("deprecation")
    default void sendEntityLivingSpawnPacket(ClientboundAddMobPacketHandle packet, DataWatcher metadata) {
        if (packet.hasDataWatcherSupport()) {
            packet.setDataWatcher(metadata);
            send(packet);
        } else {
            send(packet);
            send(ClientboundSetEntityDataPacketHandle.createNew(packet.getEntityId(), metadata, true));
        }
    }

    /**
     * Sends the spawn packet for a named entity. On MC 1.15 and later the metadata for the entity is sent separate
     * from the spawn packet of the named entity.
     *
     * @param packet
     * @param metadata
     */
    @SuppressWarnings("deprecation")
    default void sendNamedEntitySpawnPacket(ClientboundAddPlayerPacketHandle packet, DataWatcher metadata) {
        if (packet.hasDataWatcherSupport()) {
            packet.setDataWatcher(metadata);
            send(packet);
        } else {
            send(packet);
            send(ClientboundSetEntityDataPacketHandle.createNew(packet.getEntityId(), metadata, true));
        }
    }

    /**
     * Sends a Team packet to this player that disables collision caused by an Entity
     *
     * @param entityUUID UUID of the Entity
     */
    default void sendDisableCollision(UUID entityUUID) {
        getTrainCarts().getTeamProvider().noCollisionTeam().join(this, entityUUID);
    }

    /**
     * Sends a Team packet to this player that disables collision caused by
     * a number of entities.
     *
     * @param entityUUIDs UUID of the Entities to disable collision for
     */
    default void sendDisableCollision(Iterable<UUID> entityUUIDs) {
        getTrainCarts().getTeamProvider().noCollisionTeam().join(this, entityUUIDs);
    }

    /**
     * Gets whether the Player is logged on and has a living Entity on a World.
     * If the player is respawning, this returns False. If it's important to know
     * whether the player logged off, use {@link #isConnected()} instead.
     *
     * @return True if the Player is alive and connected
     */
    default boolean isValid() {
        return getPlayer().isValid();
    }

    /**
     * Gets whether the Player is still connected to the server, and has joined it
     * (past the login phase). This also returns True if the player is still connected
     * but is dead and on the respawn screen.
     *
     * @return True if the Player is still connected to the server and has joined it
     */
    default boolean isConnected() {
        Player player = getPlayer();
        return player.isValid() || Bukkit.getPlayer(player.getUniqueId()) == player;
    }

    /**
     * Gets the PlayerClientSynchronizer instance for a Player. This is used to send packets
     * to the client, and wait for the client to acknowledge them. Then a callback is called
     * on the server end.<br>
     * <br>
     * This is primarily useful to send position updates to the client and know when those
     * have been applied. This accounts for (large) client latency.
     *
     * @return PlayerClientSynchronizer
     */
    default PlayerClientSynchronizer getClientSynchronizer() {
        return getTrainCarts().getPlayerClientSynchronizerProvider().forPlayer(getPlayer());
    }

    /**
     * Creates a packet listener, for this Player viewer only.
     * Must call {@link PlayerPacketListener#enable()} before it is active.
     * Can call disable to temporarily stop it, and terminate to shut down the packet
     * listener forever. Is automatically stopped when this player quits the server.
     *
     * @param packetListener PacketListener
     * @param packetTypes PacketTypes to listen for (receive OR send)
     * @return PlayerPacketListener to enable/disable the listener. Also grants access
     *         to the original packet listener implementation passed in.
     * @param <L> PacketListener implementation type
     */
    default <L extends PacketListener> PlayerPacketListener<L> createPacketListener(L packetListener, PacketType... packetTypes) {
        TrainCarts trainCarts = getTrainCarts();
        return trainCarts.getPlayerPacketListenerProvider().create(
                        getPlayer(), packetListener, packetTypes);
    }

    /**
     * Creates a spectated fake player controller that can spawn a fake player,
     * spectate it and synchronize movement.
     *
     * @return Spectated fake player controller
     */
    default SpectatedFakePlayer createSpectatedFakePlayer() {
        return createSpectatedFakePlayer(null);
    }

    /**
     * Creates a spectated fake player controller that can spawn a fake player,
     * spectate it and synchronize movement.
     *
     * @param manager Optional attachment manager used for spawning virtual entities
     * @return Spectated fake player controller
     */
    default SpectatedFakePlayer createSpectatedFakePlayer(AttachmentManager manager) {
        final TrainCarts plugin = getTrainCarts();
        if (plugin == null || !plugin.isEnabled() || !isConnected()) {
            throw new IllegalStateException("Player is not connected");
        }

        final AttachmentViewer viewer = plugin.getAttachmentViewer(getPlayer());
        if (viewer instanceof TrainCartsAttachmentViewer) {
            return ((TrainCartsAttachmentViewer) viewer).createSpectatedFakePlayer(manager);
        }
        throw new IllegalStateException("TrainCartsAttachmentViewer unavailable");
    }

    /**
     * Creates a head-only spectated fake player controller.
     *
     * @return Head-only spectated fake player controller
     */
    default SpectatedFakePlayerHead createSpectatedFakePlayerHead() {
        return createSpectatedFakePlayerHead(null);
    }

    /**
     * Creates a head-only spectated fake player controller.
     *
     * @param manager Optional attachment manager used for spawning virtual entities
     * @return Head-only spectated fake player controller
     */
    default SpectatedFakePlayerHead createSpectatedFakePlayerHead(AttachmentManager manager) {
        final TrainCarts plugin = getTrainCarts();
        if (plugin == null || !plugin.isEnabled() || !isConnected()) {
            throw new IllegalStateException("Player is not connected");
        }

        final AttachmentViewer viewer = plugin.getAttachmentViewer(getPlayer());
        if (viewer instanceof TrainCartsAttachmentViewer) {
            return ((TrainCartsAttachmentViewer) viewer).createSpectatedFakePlayerHead(manager);
        }
        throw new IllegalStateException("TrainCartsAttachmentViewer unavailable");
    }

    /**
     * Gets the spectated fake player session this viewer client is currently relying on.
     * This can still return a stopped session for a short period until client synchronization
     * after stop() completes.
     *
     * @return client-active spectated fake player, or null if none is active
     */
    default SpectatedFakePlayer getClientActiveSpectatedFakePlayer() {
        final TrainCarts plugin = getTrainCarts();
        if (plugin == null || !plugin.isEnabled() || !isConnected()) {
            return null;
        }

        final AttachmentViewer viewer = plugin.getAttachmentViewer(getPlayer());
        if (viewer instanceof TrainCartsAttachmentViewer) {
            return ((TrainCartsAttachmentViewer) viewer).getClientActiveSpectatedFakePlayer();
        }
        return null;
    }

    /**
     * Public API for tracking and reading player view rotation changes. Primarily used to read incoming
     * player rotation changes while the player is spectating another entity.
     */
    interface ViewRotationTracker {
        ViewRotationTracker NOOP = new ViewRotationTracker() {
            @Override
            public void setUsePitchAdjustment(boolean usePitchAdjustment) {
            }

            @Override
            public void setRotation(Rotation rotation) {
            }

            @Override
            public void enable() {
            }

            @Override
            public void stop() {
            }

            @Override
            public Rotation readAndResetRotationChange() {
                return Rotation.ZERO;
            }

            @Override
            public Rotation getLastRotation() {
                return null;
            }
        };

        /**
         * Enables this tracker. Starts listening to changes and starts updating the values read from
         * {@link #readAndResetRotationChange()} and {@link #getLastRotation()}. Call after setting
         * up the other options of this tracker.
         */
        void enable();

        /**
         * Stops this tracker. No longer updates rotation changes after this is called. If another tracker
         * started meanwhile, does nothing but does still disable this tracker.
         */
        void stop();

        /**
         * Gets the yaw and pitch change that have accumulated since the last time this method was called.
         *
         * @return Read rotation changes
         */
        Rotation readAndResetRotationChange();

        /**
         * Gets the last-known absolute rotation of the actual player client.
         *
         * @return Last rotation
         */
        Rotation getLastRotation();

        /**
         * Sets the initial rotation this tracker will have, even before the player's rotation is read. Further look changes
         * by the player will become a delta on top of this rotation. If called after the tracker is enabled, this
         * will reset rotation to a new value without {@link #readAndResetRotationChange()} detecting it.
         *
         * @param rotation Rotation
         */
        void setRotation(Rotation rotation);

        /**
         * Sets whether to automatically adjust the player's pitch to stay within 15 degrees from 0. This will sync an update
         * to the player resetting back to 0, allowing for infinite pitch rotation.
         *
         * @param usePitchAdjustment True to enable pitch adjustment logic
         */
        void setUsePitchAdjustment(boolean usePitchAdjustment);

        /**
         * Sets the initial rotation this tracker will have, even before the player's rotation is read. Further look changes
         * by the player will become a delta on top of this rotation. If called after the tracker is enabled, this
         * will reset rotation to a new value without {@link #readAndResetRotationChange()} detecting it.
         *
         * @param yaw Rotation yaw
         * @param pitch Rotation pitch
         */
        default void setRotation(float yaw, float pitch) {
            setRotation(new Rotation(yaw, pitch));
        }

        /**
         * Immutable yaw/pitch rotation values.
         */
        final class Rotation {
            public static final Rotation ZERO = new Rotation(0.0f, 0.0f);

            public final float yaw;
            public final float pitch;

            public Rotation(float yaw, float pitch) {
                this.yaw = yaw;
                this.pitch = pitch;
            }

            public static Rotation fromPlayerEye(Location eyeLocation) {
                return new Rotation(eyeLocation.getYaw(), eyeLocation.getPitch());
            }

            public static Rotation add(Rotation a, Rotation b) {
                return new Rotation(a.yaw + b.yaw, a.pitch + b.pitch);
            }

            public static Rotation subtract(Rotation a, Rotation b) {
                return new Rotation(a.yaw - b.yaw, a.pitch - b.pitch);
            }

            @Override
            public String toString() {
                return "Rotation{yaw=" + yaw + ", pitch=" + pitch + "}";
            }
        }
    }

    /**
     * Starts a new view rotation tracking session that captures incoming yaw/pitch changes
     * from the player. If another session was active before, it is replaced.
     *
     * @return New active view rotation tracker session
     */
    default ViewRotationTracker startViewRotationTracking() {
        final TrainCarts plugin = getTrainCarts();
        if (plugin == null || !plugin.isEnabled() || !isConnected()) {
            return ViewRotationTracker.NOOP;
        }

        final AttachmentViewer viewer = plugin.getAttachmentViewer(getPlayer());
        if (viewer instanceof TrainCartsAttachmentViewer) {
            return ((TrainCartsAttachmentViewer) viewer).startViewRotationTracking();
        }

        return ViewRotationTracker.NOOP;
    }

    /**
     * Gets the Entity ID of the Player
     *
     * @return Player entity ID
     */
    default int getEntityId() {
        return getPlayer().getEntityId();
    }

    /**
     * Evaluates a logical expression against the game version supported by this viewer.
     * Will make use of API's such as ViaVersion to detect the actual game version of the player.
     *
     * @param operand to evaluate (>, >=, ==, etc.)
     * @param rightSide value on the right side of the operand
     * @return True if the evaluation succeeds, False if not
     */
    default boolean evaluateGameVersion(String operand, String rightSide) {
        return PlayerUtil.evaluateGameVersion(getPlayer(), operand, rightSide);
    }

    /**
     * Gets whether this viewer, and the server itself, can support the use of display entities.
     * If true, a display entity can be spawned for this player. If false, armorstands should be used.
     *
     * @return True if the display entity is supported by this viewer
     */
    default boolean supportsDisplayEntities() {
        return CommonCapabilities.HAS_DISPLAY_ENTITY && evaluateGameVersion(">=", "1.19.4");
    }

    /**
     * Gets whether this viewer, and the server itself, can support the use of display entities
     * and teleporting them smoothly with interpolation. This is since 1.20.2.
     *
     * @return True if display entity location interpolation is supported for this client
     */
    default boolean supportsDisplayEntityLocationInterpolation() {
        // Note: 26.3 appears to have a client-side bug where trying to move a display entity around,
        // causes random stutters and glitches that I can't find a workaround for.
        // Related? https://report.bugs.mojang.com/servicedesk/customer/portal/2/MC-311974
        return CommonCapabilities.HAS_DISPLAY_ENTITY_LOCATION_INTERPOLATION
                && evaluateGameVersion(">=", "1.20.2")
                && evaluateGameVersion("<", " 26.3");
    }

    /**
     * Gets whether this viewer, and the server itself, is capable of sending a relative camera rotation
     * update to this player. Minecraft 1.21.2 - 1.21.8 do not support this.
     *
     * @return True if relative camera rotation updates are supported
     */
    default boolean supportsRelativeRotationUpdate() {
        return (Common.evaluateMCVersion("<", "1.21.2") || Common.evaluateMCVersion(">=", "1.21.9")) &&
                (evaluateGameVersion("<", "1.21.2") || evaluateGameVersion(">=", "1.21.9"));
    }

    /**
     * Gets whether this viewer, and the server itself, supports sending multi-step movement packets for entities.
     * This is a feature since 26.3 that allows the interpolation ticks to be changed for movement updates, and also
     * allows chaining multiple updates in a row.
     *
     * @return True if multi-step movement updates are supported for this viewer
     */
    default boolean supportsMultiStepMovement() {
        return Common.evaluateMCVersion(">=", "26.3") && evaluateGameVersion(">=", "26.3");
    }

    /**
     * Gets the offset at which a player sits on a surface. Mounts must be adjusted to take this
     * into account.
     *
     * @return ArmorStand butt offset. Game version-dependent.
     */
    default double getArmorStandButtOffset() {
        return evaluateGameVersion(">=", "1.20.2") ? 0.0 : 0.27;
    }

    /**
     * Resets the glow color of an entity
     *
     * @param entityUUID Entity UUID
     */
    default void resetGlowColor(UUID entityUUID) {
        getTrainCarts().getGlowColorTeamProvider().reset(this, entityUUID);
    }

    /**
     * Sets a glow color for an entity
     *
     * @param entityUUID Entity UUID
     * @param color Desired color. Null to reset.
     */
    default void updateGlowColor(UUID entityUUID, ChatColor color) {
        getTrainCarts().getGlowColorTeamProvider().update(this, entityUUID, color);
    }

    /**
     * Sets a glow color for an entity
     *
     * @param entityUUIDs Entity UUIDs
     * @param color Desired color. Null to reset.
     */
    default void updateGlowColor(Iterable<UUID> entityUUIDs, ChatColor color) {
        getTrainCarts().getGlowColorTeamProvider().update(this, entityUUIDs, color);
    }

    /**
     * Obtains the AttachmentViewer implementation best suited for a Player.
     * If TrainCarts is enabled and the player is still online, uses the TrainCarts
     * implementation with optimized APIs. Otherwise uses the
     * {@link #fallback(Player)} implementation.
     *
     * @param player Player
     * @return AttachmentViewer
     */
    static AttachmentViewer forPlayer(final Player player) {
        TrainCarts trainCarts = TrainCarts.plugin;
        if (trainCarts != null && trainCarts.isEnabled()) {
            return trainCarts.getAttachmentViewer(player);
        } else {
            return fallback(player);
        }
    }

    /**
     * Starts controlling the movement of this viewer. This causes the player to lose direct
     * control over W/A/S/D movement controls, and allows the caller to send new positions
     * to this player. The player is smoothly moved to these new positions.<br>
     * <br>
     * If someone else was controlling movement before, their control is ended.
     *
     * @return MovementController
     */
    default MovementController controlMovement() {
        return controlMovement(MovementController.Options.create());
    }

    /**
     * Starts controlling the movement of this viewer. This causes the player to lose direct
     * control over W/A/S/D movement controls, and allows the caller to send new positions
     * to this player. The player is smoothly moved to these new positions.<br>
     * <br>
     * If someone else was controlling movement before, their control is ended.
     *
     * @param options Extra options to configure movement controller behavior
     * @return MovementController
     */
    default MovementController controlMovement(MovementController.Options options) {
        TrainCarts plugin = getTrainCarts();
        if (plugin.isEnabled() && isConnected()) {
            return plugin.getAttachmentViewer(getPlayer()).controlMovement(options);
        } else {
            return MovementController.DISABLED;
        }
    }

    /**
     * If someone had called {@link #controlMovement()} before, stops this controller.
     */
    default void stopControllingMovement() {
        TrainCarts plugin = getTrainCarts();
        if (plugin.isEnabled()) {
            plugin.getAttachmentViewer(getPlayer()).stopControllingMovement();
        }
    }

    /**
     * Creates a new CollisionSurface instance for this player that is used to built up a collision
     * geometry the player can walk on / prevents movement. Call
     * {@link CollisionSurface#setShape(OrientedBoundingBox)} to initialize the
     * surface. Call {@link CollisionSurface#remove()} to disable the surface again (de-spawn).
     *
     * @return CollisionSurface
     */
    default CollisionSurface createCollisionSurface() {
        return createCollisionSurface(CollisionSurface.DEFAULT_SHULKER_VIEW_DISTANCE);
    }

    /**
     * Creates a new CollisionSurface instance for this player that is used to built up a collision
     * geometry the player can walk on / prevents movement. Call
     * {@link CollisionSurface#setShape(OrientedBoundingBox)} to initialize the
     * surface. Call {@link CollisionSurface#remove()} to disable the surface again (de-spawn).
     *
     * @param shulkerViewDistance Distance in blocks from which players can see this surface spawn in
     *                            as shulker boxes when the surface is not moving.
     *                            Set to Integer.MAX_VALUE if it should always be visible.
     * @return CollisionSurface
     */
    default CollisionSurface createCollisionSurface(int shulkerViewDistance) {
        TrainCarts plugin = getTrainCarts();
        if (plugin.isEnabled() && isConnected()) {
            return plugin.getAttachmentViewer(getPlayer()).createCollisionSurface(shulkerViewDistance);
        } else {
            return CollisionSurface.DISABLED;
        }
    }

    /**
     * Takes the Player's Eye location and resolves the first collision found. This is used in debug surface
     * commands to dump details about surfaces.
     *
     * @return CollisionSurface that was hit first in the sweep, or {@link CollisionSurface#DISABLED} if none are in view of the Player
     */
    default CollisionSurface debugFindCollisionSurface() {
        TrainCarts plugin = getTrainCarts();
        if (plugin.isEnabled() && isConnected()) {
            return plugin.getAttachmentViewer(getPlayer()).debugFindCollisionSurface();
        } else {
            return CollisionSurface.DISABLED;
        }
    }

    /**
     * Gets the active collision surface this player is currently (or last) standing on.
     * Returns null if no collision surface is active for this player.
     *
     * @return Active collision surface, or null if none
     */
    default CollisionSurface getActiveSurface() {
        TrainCarts plugin = getTrainCarts();
        if (plugin.isEnabled() && isConnected()) {
            return plugin.getAttachmentViewer(getPlayer()).getActiveSurface();
        } else {
            return null;
        }
    }

    /**
     * Iterates all stationary collision surfaces using a range of absolute block coordinates
     * that intersect them. These surfaces are created when {@link #createCollisionSurface()} is called
     * but the surface does not move. These spawn actual surfaces the player can walk on. Use this method
     * to perform hit-testing against these surfaces.
     *
     * @param minX Minimum x coordinate (inclusive)
     * @param minY Minimum y coordinate (inclusive)
     * @param minZ Minimum z coordinate (inclusive)
     * @param maxX Maximum x coordinate (inclusive)
     * @param maxY Maximum y coordinate (inclusive)
     * @param maxZ Maximum z coordinate (inclusive)
     * @param action to perform on each shulker that is within the specified bounds
     */
    default void forAllStationaryCollisionElements(int minX, int minY, int minZ, int maxX, int maxY, int maxZ, Consumer<StationaryCollisionElement> action) {
        TrainCarts plugin = getTrainCarts();
        if (plugin.isEnabled() && isConnected()) {
            plugin.getAttachmentViewer(getPlayer()).forAllStationaryCollisionElements(
                    minX, minY, minZ, maxX, maxY, maxZ,
                    action
            );
        }
    }

    /**
     * Obtains a fallback AttachmentViewer implementation, to be used when only
     * a Player input is provided.
     *
     * @param player
     * @return AttachmentViewer
     */
    static AttachmentViewer fallback(final Player player) {
        return new AttachmentViewer() {
            @Override
            public TrainCarts getTrainCarts() {
                return TrainCarts.plugin;
            }

            @Override
            public Player getPlayer() {
                return player;
            }

            @Override
            public VehicleMountController getVehicleMountController() {
                return PlayerUtil.getVehicleMountController(player);
            }

            @Override
            public NetworkInterface getSmoothCoastersNetwork() {
                return null; // Let the API decide
            }

            @Override
            public void send(CommonPacket packet) {
                PacketUtil.sendPacket(player, packet);
            }

            @Override
            public void send(PacketHandle packet) {
                PacketUtil.sendPacket(player, packet);
            }

            @Override
            public void sendSilent(CommonPacket packet) {
                PacketUtil.sendPacket(player, packet, false);
            }

            @Override
            public void sendSilent(PacketHandle packet) {
                PacketUtil.sendPacket(player, packet, false);
            }

            @Override
            public int hashCode() {
                return player.hashCode();
            }

            @Override
            public boolean equals(Object o) {
                if (o == this) {
                    return true;
                } else if (o instanceof AttachmentViewer) {
                    return ((AttachmentViewer) o).getPlayer() == player;
                } else {
                    return false;
                }
            }
        };
    }

    /**
     * Adapts a Player Iterable and calls {@link #fallback(Player)} on every element.
     *
     * @param players Player Iterable
     * @return Iterable of Attachment Viewers
     */
    public static Iterable<AttachmentViewer> fallbackIterable(Iterable<Player> players) {
        return () -> new Iterator<AttachmentViewer>() {
            private final Iterator<Player> baseIter = players.iterator();

            @Override
            public boolean hasNext() {
                return baseIter.hasNext();
            }

            @Override
            public AttachmentViewer next() {
                return fallback(baseIter.next());
            }

            @Override
            public void remove() {
                baseIter.remove();
            }

            @Override
            public void forEachRemaining(Consumer<? super AttachmentViewer> action) {
                baseIter.forEachRemaining(p -> action.accept(fallback(p)));
            }
        };
    }

    /**
     * An active movement controller set on this viewer
     */
    interface MovementController {
        /** A disabled no-op movement controller */
        MovementController DISABLED = new MovementController() {
            @Override
            public void stop() {
            }

            @Override
            public boolean hasStopped() {
                return true;
            }

            @Override
            public Input getInput() {
                return Input.NONE;
            }

            @Override
            public boolean update(
                    Vector position,
                    OrientationMode orientationMode,
                    Quaternion orientation,
                    Consumer<PlayerMovementController.BlockCollisionEvent> onBlockCollision
            ) {
                return false;
            }
        };

        /**
         * Stops this movement controller. The player will regain control over their
         * own character.
         */
        void stop();

        /**
         * Gets whether {@link #stop()} was called, the player has logged off or someone
         * else took over movement control. If stopped, further updates
         * have no effect.
         *
         * @return True if this movement has controlled has stopped
         */
        boolean hasStopped();

        /**
         * Runs server-side logic without a flight permission temporarily granted
         * by this controller.
         *
         * @param action Logic to run
         */
        default void runWithoutForcedFlight(Runnable action) {
            action.run();
        }

        /**
         * Gets the latest input received from the player while controlling it. If this
         * controller {@link #hasStopped()}, returns no more inputs.
         *
         * @return Latest Input snapshot state from the player
         */
        Input getInput();

        /**
         * Sends a new player position and look-orientation to the player. The player
         * will be updated to move to this new position and have its look-orientation
         * updated to reflect the new absolute orientation.
         *
         * @param position New position for the Player viewer
         * @param orientationMode Mode by which the orientation parameter is used
         * @param orientation New look-orientation for the Player viewer.
         * @param onBlockCollision Callback fired when movement collides with a block
         *                         (or stationary collision element). The callback can call
         *                         {@link PlayerMovementController.BlockCollisionEvent#stopSimulation()} to stop movement
         *                         control and hand movement back.
         * @return True if the update was applied, False if the controller was/has been stopped
         *         due to being stopped.
         */
        boolean update(
                Vector position,
                OrientationMode orientationMode,
                Quaternion orientation,
                Consumer<PlayerMovementController.BlockCollisionEvent> onBlockCollision
        );

        /**
         * Sends a new player position to the player. Look-orientation is not updated
         * and kept to the value of whatever it was before.
         *
         * @param position New position for the Player viewer
         * @param onBlockCollision Callback fired when movement collides with a block
         *                         (or stationary collision element). The callback can call
         *                         {@link PlayerMovementController.BlockCollisionEvent#stopSimulation()} to stop movement
         *                         control and hand movement back.
         * @return True if the update was applied, False if the controller was/has been stopped
         *         due to being stopped.
         */
        default boolean update(Vector position, Consumer<PlayerMovementController.BlockCollisionEvent> onBlockCollision) {
            return update(position, OrientationMode.NONE, null, onBlockCollision);
        }

        /**
         * Sends a new player position and look-orientation to the player. The player
         * will be updated to move to this new position and have its look-orientation
         * updated to reflect the new absolute orientation.
         *
         * @param position New position for the Player viewer
         * @param orientationMode Mode by which the orientation parameter is used
         * @param orientation New look-orientation for the Player viewer.
         * @return True if the update was applied, False if the controller was/has been stopped
         */
        default boolean update(Vector position, OrientationMode orientationMode, Quaternion orientation) {
            return update(position, orientationMode, orientation, null);
        }

        /**
         * Sends a new player position to the player. Look-orientation is not updated
         * and kept to the value of whatever it was before.
         *
         * @param position New position for the Player viewer
         * @return True if the update was applied, False if the controller was/has been stopped
         */
        default boolean update(Vector position) {
            return update(position, (Consumer<PlayerMovementController.BlockCollisionEvent>) null);
        }

        /**
         * Way by which this movement controller updates the player view using the orientation.
         */
        enum OrientationMode {
            /** No orientation will be updated at all, value is ignored */
            NONE,
            /**
             * Sets a new base orientation, but does not trigger any orientation change for the player.
             * Use this when the orientation changes radically (player is being moved by something new).
             */
            ABSOLUTE_RESET,
            /**
             * Forces the player to look into the yaw/pitch direction using this orientation specified, and
             * sets this value as a new absolute.
             */
            ABSOLUTE_LOOK_AT,
            /**
             * Pushes a new absolute orientation value. The delta between the previous orientation is tracked,
             * and the player view is rotated along with it.
             */
            ABSOLUTE,
            /**
             * Pushes a new relative orientation value. The player view is rotated by this value.
             */
            RELATIVE
        }

        /**
         * Options for movement control
         */
        final class Options {
            private boolean preserveInput = false;
            private boolean syncAsArmorStand = true;
            private Vector initialMotion = null;

            /**
             * Creates new MovementController Options with the default configuration
             *
             * @return New Options
             */
            public static Options create() {
                return new Options();
            }

            private Options() {
            }

            /**
             * Sets whether to preserve the original input from the Player. Is false by default.
             * If true, then the controls from the Player will still be handled by the server
             * as if they are steering controls / player inputs.
             *
             * @param preserve True to preserve player input as steering controls
             * @return this
             */
            public Options preserveInput(boolean preserve) {
                preserveInput = preserve;
                return this;
            }

            /**
             * Sets whether position updates are synchronized as if the player is an Armorstand entity.
             * This makes it so that the client view moves in sync with surrounding armor stand entities.
             * This applies to predicted movement controllers; spectated movement uses the normal
             * client interpolation of virtual entities. This is true by default.
             *
             * @param sync Whether to sync as armorstand. True by default.
             * @return this
             */
            public Options syncAsArmorstand(boolean sync) {
                syncAsArmorStand = sync;
                return this;
            }

            /**
             * Sets the initial motion to apply when movement control starts.
             * If not set, defaults to no initial motion.
             *
             * @param initialMotion Initial motion vector
             * @return this
             */
            public Options initialMotion(Vector initialMotion) {
                this.initialMotion = (initialMotion == null) ? null : initialMotion.clone();
                return this;
            }

            /**
             * Gets the current setting of {@link #preserveInput(boolean)}
             *
             * @return Whether player input is preserved as steering controls
             */
            public boolean isPreserveInput() {
                return preserveInput;
            }

            /**
             * Gets the current setting of {@link #syncAsArmorstand(boolean)}
             *
             * @return True if position updates are re-interpolated as armorstand movement
             */
            public boolean isSyncAsArmorStand() {
                return syncAsArmorStand;
            }

            /**
             * Gets the configured initial motion to apply when movement control starts.
             *
             * @return Initial motion, or null if unset
             */
            public Vector getInitialMotion() {
                return (initialMotion == null) ? null : initialMotion.clone();
            }
        }
    }

    /**
     * Snapshot state of the input state received from a player. On older versions
     * of Minecraft this reflects the steering controls.
     */
    final class Input {
        /** No input (all false) */
        public static final Input NONE = of(false, false, false, false, false, false, false);

        private final boolean left, right, forwards, backwards, jumping, sneaking, sprinting;

        public static Input of(boolean left, boolean right, boolean forwards, boolean backwards, boolean jumping, boolean sneaking, boolean sprinting) {
            return new Input(left, right, forwards, backwards, jumping, sneaking, sprinting);
        }

        public static Input fromVehicleSteer(ServerboundPlayerInputPacketHandle packet) {
            return of(packet.isLeft(), packet.isRight(), packet.isForward(), packet.isBackward(),
                    packet.isJump(), packet.isUnmount(), packet.isSprint());
        }

        private Input(boolean left, boolean right, boolean forwards, boolean backwards, boolean jumping, boolean sneaking, boolean sprinting) {
            this.left = left;
            this.right = right;
            this.forwards = forwards;
            this.backwards = backwards;
            this.jumping = jumping;
            this.sneaking = sneaking;
            this.sprinting = sprinting;
        }

        /**
         * Gets whether the player is strafing left (holding A)
         *
         * @return True if player is strafing left
         */
        public boolean left() {
            return left;
        }

        /**
         * Gets whether the player is strafing right (holding D)
         *
         * @return True if player is strafing right
         */
        public boolean right() {
            return right;
        }

        /**
         * Gets whether the player is walking forwards (holding W)
         *
         * @return True if player is walking forwards
         */
        public boolean forwards() {
            return forwards;
        }

        /**
         * Gets whether the player is walking backwards (holding S)
         *
         * @return True if player is walking backwards
         */
        public boolean backwards() {
            return backwards;
        }

        /**
         * Gets whether the player is jumping (holding spacebar)
         *
         * @return True if player is holding the jump key
         */
        public boolean jumping() {
            return jumping;
        }

        /**
         * Gets whether the player is sneaking (holding sneak button / exit vehicle button)
         *
         * @return True if player is holding the sneak key
         */
        public boolean sneaking() {
            return sneaking;
        }

        /**
         * Gets whether the player is sprinting (double-tapped W)
         *
         * @return True if player is sprinting
         */
        public boolean sprinting() {
            return sprinting;
        }

        /**
         * Gets whether any of the left/right/forwards/backwards keys are held
         * pressed by the player
         *
         * @return True if there is walking input
         */
        public boolean hasWalkInput() {
            return left || right || forwards || backwards;
        }

        /**
         * Gets whether the player is walking, and is strafing diagonally.
         * This means either forwards/backwards and a left/right input is active.
         * Does not check vertical motion (jump/sneak).
         *
         * @return True if walking diagonally
         */
        public boolean hasDiagonalWalkInput() {
            return (left != right) && (forwards != backwards);
        }

        /**
         * Returns 1.0 when moving {@link #left()}, -1.0 when moving {@link #right()}
         * and 0.0 if neither or both inputs are active.
         *
         * @return Sideways sig num [0.0, -1.0, 1.0]
         */
        public double sidewaysSigNum() {
            return (left == right) ? 0.0 : (left ? 1.0 : -1.0);
        }

        /**
         * Returns 1.0 when moving {@link #forwards()}, -1.0 when moving {@link #backwards()}
         * and 0.0 if neither or both inputs are active.
         *
         * @return Forwards sig num [0.0, -1.0, 1.0]
         */
        public double forwardsSigNum() {
            return (forwards == backwards) ? 0.0 : (forwards ? 1.0 : -1.0);
        }

        /**
         * Returns 1.0 when {@link #jumping()}, -1.0 when {@link #sneaking()}
         * and 0.0 if neither or both inputs are active.
         *
         * @return Vertical input sig num [0.0, -1.0, 1.0]
         */
        public double verticalSigNum() {
            return (jumping == sneaking) ? 0.0 : (jumping ? 1.0 : -1.0);
        }

        /**
         * Returns a new Input with the {@link #sprinting()} value changed
         * to a new one.
         *
         * @param newSprinting New sprinting value
         * @return Updated Input
         */
        public Input withSprinting(boolean newSprinting) {
            return of(left, right, forwards, backwards, jumping, sneaking, newSprinting);
        }

        /**
         * Creates a new vehicle steer packet with these inputs. This packet can be
         * received on the server and treated as (fake) input from the player.
         *
         * @return New PacketPlayInSteerVehicleHandle
         */
        public ServerboundPlayerInputPacketHandle createSteerPacket() {
            return ServerboundPlayerInputPacketHandle.createNew(
                    left, right, forwards, backwards,
                    jumping, sneaking, sprinting);
        }

        @Override
        public boolean equals(Object o) {
            if (o == this) {
                return true;
            } else if (o instanceof Input) {
                Input other = (Input) o;
                return left == other.left && right == other.right &&
                        forwards == other.forwards && backwards == other.backwards &&
                        jumping == other.jumping && sneaking == other.sneaking &&
                        sprinting == other.sprinting;
            } else {
                return false;
            }
        }

        @Override
        public String toString() {
            StringBuilder str = new StringBuilder();
            str.append("Input{");
            appendIf(str, left, "left ");
            appendIf(str, right, "right ");
            appendIf(str, forwards, "forwards ");
            appendIf(str, backwards, "backwards ");
            appendIf(str, jumping, "jumping ");
            appendIf(str, sneaking, "sneaking ");
            appendIf(str, sprinting, "sprinting ");
            if (str.charAt(str.length() - 1) == ' ') {
                str.replace(str.length() - 1, str.length(), "");
            }
            str.append("}");
            return str.toString();
        }

        private static void appendIf(StringBuilder str, boolean condition, String text) {
            if (condition) {
                str.append(text);
            }
        }

        /** Method to get the last known player input using Bukkit API. Available since 1.21.3. */
        private static final Function<Player, Input> PLAYER_COMPOSED_INPUT_FUNCTION = getPlayerInputMethod();
        private static Function<Player, Input> getPlayerInputMethod() {
            // Only available on 1.21.3+
            if (CommonBootstrap.evaluateMCVersion("<", "1.21.3")) {
                return player -> Input.NONE;
            }

            try {
                final ClassResolver resolver = new ClassResolver();
                resolver.setClassLoader(AttachmentViewer.class.getClassLoader());
                resolver.setDeclaredClass(AttachmentViewer.class);
                MethodDeclaration getInputDec = new MethodDeclaration(resolver, "" +
                        "public static AttachmentViewer$Input getInput(org.bukkit.entity.Player player) {\n" +
                        "    org.bukkit.Input input = player.getCurrentInput();\n" +
                        "    return AttachmentViewer$Input.of(\n" +
                        "        input.isLeft(), input.isRight(), input.isForward(), input.isBackward(),\n" +
                        "        input.isJump(), input.isSneak(), input.isSprint()\n" +
                        "    );\n" +
                        "}");

                final FastMethod<Input> fast = new FastMethod<>();
                fast.init(getInputDec);
                fast.forceInitialization();
                return player -> fast.invoke(null, player);
            } catch (final Throwable t) {
                return player -> {
                    throw new UnsupportedOperationException("Failed to read player input", t);
                };
            }
        }

        /**
         * Gets the last-known Server-received input of a Player. Only works on Minecraft 1.21.3+, returns just
         * {@link #NONE} on versions prior.
         *
         * @param player Player
         * @return Input of that Player
         */
        public static Input ofPlayer(Player player) {
            return PLAYER_COMPOSED_INPUT_FUNCTION.apply(player);
        }
    }
}
