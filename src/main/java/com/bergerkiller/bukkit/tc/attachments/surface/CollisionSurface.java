package com.bergerkiller.bukkit.tc.attachments.surface;

import com.bergerkiller.bukkit.common.math.OrientedBoundingBox;
import com.bergerkiller.bukkit.tc.attachments.api.Attachment;
import com.bergerkiller.bukkit.tc.attachments.api.AttachmentManager;
import com.bergerkiller.bukkit.tc.attachments.api.AttachmentViewer;
import com.bergerkiller.bukkit.tc.attachments.control.CartAttachmentPlatform;
import com.bergerkiller.bukkit.tc.controller.MinecartGroup;
import com.bergerkiller.bukkit.tc.controller.MinecartMember;
import com.bergerkiller.bukkit.tc.controller.components.AttachmentControllerMember;

/**
 * A single collision surface. When first created the surface is cleared.
 * Call {@link #setShape(OrientedBoundingBox)} to set the position, orientation
 * and size of the 2D surface. Then it becomes part of the collision surface
 * simulation, and players will be able to walk on it.
 */
public interface CollisionSurface {
    /** Surface used for disconnected players or when the plugin is disabled */
    CollisionSurface DISABLED = new CollisionSurface() {
        @Override
        public int getUpdateCounter() {
            return 0;
        }

        @Override
        public boolean isSimulated() {
            return false;
        }

        @Override
        public boolean isShulkerGrid() {
            return false;
        }

        @Override
        public void setSimulated(boolean simulated) {
        }

        @Override
        public void setUseShulkerGrid(boolean useShulkers) {
        }

        @Override
        public void setViewLock(boolean viewLock) {
        }

        @Override
        public CartAttachmentPlatform.Color getShulkerColor() {
            return CartAttachmentPlatform.Color.DEFAULT;
        }

        @Override
        public void setShulkerColor(CartAttachmentPlatform.Color color) {
        }

        @Override
        public CollisionSurfaceMaterial getMaterial() {
            return CollisionSurfaceMaterial.AIR;
        }

        @Override
        public void setMaterial(CollisionSurfaceMaterial material) {
        }

        @Override
        public OrientedBoundingBox getShape() {
            return null;
        }

        @Override
        public String getDebugName() {
            return "";
        }

        @Override
        public void setDebugName(String name) {
        }

        @Override
        public void setShape(OrientedBoundingBox surface) {
        }

        @Override
        public Attachment getOwningAttachment() {
            return null;
        }

        @Override
        public void setOwningAttachment(Attachment attachment) {
        }

        @Override
        public MinecartMember<?> getOwningMember() {
            return null;
        }

        @Override
        public MinecartGroup getOwningGroup() {
            return null;
        }

        @Override
        public void remove() {
        }
    };
    /** Default distance from which shulkers spawn in when the parameter is omitted */
    int DEFAULT_SHULKER_VIEW_DISTANCE = 8;

    /**
     * Gets the update counter state. This is incremented every time
     * {@link #remove()} or {@link #setShape(OrientedBoundingBox)} is called.
     *
     * @return Update counter state value
     */
    int getUpdateCounter();

    /**
     * Gets whether this surface is simulated using the {@link PlayerCollisionSolver}. If this is the case, the player movement
     * controller is used to simulate player walking server-side. If false, then this surface is either no longer present, or
     * it is simulated using static shulkers instead.
     *
     * @return True if simulated
     */
    boolean isSimulated();

    /**
     * Gets whether this surface is presently rendered onto the the "shulker grid". This is a 2D grid on each axis of the player
     * where shulker boxes are spawned to restrict movement and provide a walking surface. This only occurs while this
     * surface is stationary and {@link #setUseShulkerGrid(boolean)} is set to true.
     *
     * @return True if this surface is rendered onto a shulker grid
     */
    boolean isShulkerGrid();

    /**
     * Sets whether this surface is simulated server-side. When set to true and the surface is not stationary or
     * using shulkers is disabled, the player movement will be server-side controlled and simulated.
     *
     * @param simulated True if simulated
     */
    void setSimulated(boolean simulated);

    /**
     * Sets whether this surface should be represented as shulker boxes on a grid when not in motion
     *
     * @param useShulkers True to spawn shulkers when stationary
     */
    void setUseShulkerGrid(boolean useShulkers);

    /**
     * Sets whether the player's view should be locked to follow the orientation changes of this surface,
     * while standing on this surface.
     *
     * @param viewLock True to lock the player's view with the movements of this surface
     */
    void setViewLock(boolean viewLock);

    /**
     * Gets the color shulker box to spawn if {@link #isShulkerGrid()} is true and this surface is not moving
     *
     * @return Shulker box color
     */
    CartAttachmentPlatform.Color getShulkerColor();

    /**
     * Sets the color shulker box to spawn if {@link #isShulkerGrid()} is true and this surface is not moving
     *
     * @param color Shulker box color
     */
    void setShulkerColor(CartAttachmentPlatform.Color color);

    /**
     * Gets the material this surface is made of
     *
     * @return CollisionSurfaceMaterial
     */
    CollisionSurfaceMaterial getMaterial();

    /**
     * Sets the material this surface is made of
     *
     * @param material CollisionSurfaceMaterial
     */
    void setMaterial(CollisionSurfaceMaterial material);

    /**
     * Gets the surface shape this surface is set to. Returns null when this surface is removed, such
     * as {@link #DISABLED}.
     * Do not modify this returned shape.
     *
     * @return OrientedBoundingBox
     */
    OrientedBoundingBox getShape();

    /**
     * Gets the name set using {@link #setDebugName(String)}. This is used for debugging purposes only.
     * Returns null if none was set.
     *
     * @return Debug name, or null if not set
     */
    String getDebugName();

    /**
     * Assigns this surface a unique name, so that it can more easily be debugged.
     *
     * @param name Debug name to set
     */
    void setDebugName(String name);

    /**
     * Sets the surface shape, represented as an oriented bounding box.
     * The surface is automatically transformed and quantized into suitable
     * wall/ceiling/floor tiles. If the player is below a flat surface, regardless
     * of orientation, it turns into ceiling tiles.<br>
     * <br>
     * Call this every tick to make a moving surface. A moving surface is simulated
     * separately using the {@link AttachmentViewer.MovementController}
     *
     * @param shape New surface shape
     */
    void setShape(OrientedBoundingBox shape);

    /**
     * Gets the attachment that owns this surface. This is the attachment that created this surface, and is responsible for updating it.
     * Is null when this surface is not owned by any attachment (created externally, not using a platform attachment for example).
     * If non-null an the attachment is a Cart Attachment, this automatically tracks what train/carts a player is standing on.
     *
     * @return Owning Attachment, or null if not owned by any attachment
     */
    Attachment getOwningAttachment();

    /**
     * Sets the attachment that owns this surface. This is the attachment that created this surface, and is responsible for updating it.
     * If non-null an the attachment is a Cart Attachment, this automatically tracks what train/carts a player is standing on.
     *
     * @param attachment Owning Attachment, or null if not owned by any attachment
     */
    void setOwningAttachment(Attachment attachment);

    /**
     * Gets the cart member that owns this surface through the owning attachment manager.
     * Returns null if this surface is not owned by a cart attachment or if that member is unloaded.
     *
     * @return owning cart member, or null if not owned by a loaded member
     */
    default MinecartMember<?> getOwningMember() {
        Attachment attachment = getOwningAttachment();
        if (attachment == null) {
            return null;
        }

        AttachmentManager manager = attachment.getManager();
        if (manager instanceof AttachmentControllerMember) {
            MinecartMember<?> member = ((AttachmentControllerMember) manager).getMember();
            return member.isUnloaded() ? null : member;
        } else {
            return null;
        }
    }

    /**
     * Gets the train group that owns this surface through the owning member.
     * Returns null if this surface is not owned by a cart attachment or if that member is unloaded.
     *
     * @return owning train group, or null if not owned by a loaded member
     */
    default MinecartGroup getOwningGroup() {
        MinecartMember<?> member = getOwningMember();
        return (member == null) ? null : member.getGroup();
    }

    /**
     * Removes this surface. If any shape has been added before it will be removed
     * in the next tick, unless the shape is updated again right after clearing.<br>
     * <br>
     * It is allowed to call {@link #setShape(OrientedBoundingBox)} afterwards, which
     * will re-add this surface.
     */
    void remove();
}
