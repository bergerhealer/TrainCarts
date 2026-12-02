package com.bergerkiller.bukkit.tc.attachments.surface;

import com.bergerkiller.bukkit.common.collections.FastTrackedUpdateSet;
import com.bergerkiller.bukkit.common.utils.MathUtil;
import com.bergerkiller.bukkit.common.wrappers.LongHashMap;
import com.bergerkiller.bukkit.tc.attachments.control.CartAttachmentPlatform;
import com.bergerkiller.generated.net.minecraft.world.phys.AABBHandle;
import org.bukkit.block.BlockFace;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Stores a 2D block grid of the floor below a Player, made up of
 * {@link CollisionFloorTileShape} instances stored there. Includes
 * a merge algorithm to find the 'top' floor that the player actually
 * uses.<br>
 * <br>
 * One or more surfaces can be created and then individually kept updated
 * as the surface shapes change.
 */
class CollisionFloorTileGrid {
    private static final double FLOOR_WALK_THRESHOLD = 0.5;
    private static final double PLAYER_HALF_WIDTH = 0.3;
    private final ShulkerTracker shulkerCache;
    private final LongHashMap<TileColumn> columns = new LongHashMap<>();
    private final FastTrackedUpdateSet<TileColumn> changedColumns = new FastTrackedUpdateSet<>();

    public CollisionFloorTileGrid(ShulkerTracker shulkerCache) {
        this.shulkerCache = shulkerCache;
    }

    /**
     * Gets the floor material that sits the the player position x/y/z specified. Returns
     * null if there is no floor here (or the material is (jumping) above it).
     *
     * @param x Foot x-coordinate
     * @param y Foot y-coordinate
     * @param z Foot z-coordinate
     * @return CollisionSurfaceMaterial, or null if there is no surface here
     */
    public CollisionSurfaceMaterial getWalkingOn(double x, double y, double z) {
        CollisionSurface surface = getWalkingOnSurface(x, y, z);
        return surface == null ? null : surface.getMaterial();
    }

    /**
     * Gets the floor surface that sits at the player position x/y/z specified. Returns
     * null if there is no floor here (or the surface is (jumping) above it).
     *
     * @param x Foot x-coordinate
     * @param y Foot y-coordinate
     * @param z Foot z-coordinate
     * @return CollisionSurface, or null if there is no surface here
     */
    public CollisionSurface getWalkingOnSurface(double x, double y, double z) {
        int center_tile_x = MathUtil.floor(x);
        int center_tile_z = MathUtil.floor(z);
        TileColumn column = columns.get(MathUtil.longHashToLong(center_tile_x, center_tile_z));
        if (column != null && column.isWalkingOn(x, y, z)) {
            return column.shapes.getSurface();
        }

        int min_x = MathUtil.floor(x - PLAYER_HALF_WIDTH);
        int max_x = MathUtil.floor(x + PLAYER_HALF_WIDTH);
        int min_z = MathUtil.floor(z - PLAYER_HALF_WIDTH);
        int max_z = MathUtil.floor(z + PLAYER_HALF_WIDTH);
        for (int tile_x = min_x; tile_x <= max_x; tile_x++) {
            for (int tile_z = min_z; tile_z <= max_z; tile_z++) {
                if (tile_x == center_tile_x && tile_z == center_tile_z) {
                    continue;
                }

                column = columns.get(MathUtil.longHashToLong(tile_x, tile_z));
                if (column != null && column.isWalkingOn(x, y, z)) {
                    return column.shapes.getSurface();
                }
            }
        }

        // Not on top of a shulker
        return null;
    }

    /**
     * Finds the first shulker top crossed by a descending player's feet.
     */
    Landing findLanding(Vector from, Vector to) {
        if (to.getY() >= from.getY()) {
            return null;
        }
        Landing best = null;
        int minX = MathUtil.floor(Math.min(from.getX(), to.getX()) - PLAYER_HALF_WIDTH);
        int maxX = MathUtil.floor(Math.max(from.getX(), to.getX()) + PLAYER_HALF_WIDTH);
        int minZ = MathUtil.floor(Math.min(from.getZ(), to.getZ()) - PLAYER_HALF_WIDTH);
        int maxZ = MathUtil.floor(Math.max(from.getZ(), to.getZ()) + PLAYER_HALF_WIDTH);
        for (TileColumn column : columns.values()) {
            if (column.tile_x < minX || column.tile_x > maxX || column.tile_z < minZ || column.tile_z > maxZ) {
                continue;
            }
            for (Shulker shulker : column.shulkers) {
                Landing landing = findLanding(from, to, shulker.getBoundingBox(), column.shapes.getSurfaceMaterial());
                if (landing != null && (best == null || landing.theta < best.theta)) {
                    best = landing;
                }
            }
        }
        return best;
    }

    static Landing findLanding(Vector from, Vector to, AABBHandle bounds, CollisionSurfaceMaterial material) {
        double top = bounds.getMaxY();
        if (to.getY() >= from.getY() || top > from.getY() || top < to.getY()) {
            return null;
        }
        double theta = (from.getY() - top) / (from.getY() - to.getY());
        double px = from.getX() + theta * (to.getX() - from.getX());
        double pz = from.getZ() + theta * (to.getZ() - from.getZ());
        if (px + PLAYER_HALF_WIDTH < bounds.getMinX()
                || px - PLAYER_HALF_WIDTH > bounds.getMaxX()
                || pz + PLAYER_HALF_WIDTH < bounds.getMinZ()
                || pz - PLAYER_HALF_WIDTH > bounds.getMaxZ()) {
            return null;
        }
        return new Landing(new Vector(px, top, pz), material, theta);
    }

    static final class Landing {
        final Vector position;
        final CollisionSurfaceMaterial material;
        final double theta;

        Landing(Vector position, CollisionSurfaceMaterial material, double theta) {
            this.position = position;
            this.material = material;
            this.theta = theta;
        }
    }

    /**
     * Called every tick to update the display of shulkers for the tiles that have been added.
     * Also cleans up tiles from cleared surfaces (that have not received further updates).
     */
    public void update() {
        // Delete shapes that were set to be cleared
        for (TileColumn column : columns.values()) {
            column.cleanupClearedTiles();
        }

        // Process all the tiles that have changed
        changedColumns.forEachAndClear(column -> {
            if (column.shapes == TileColumnShapes.EMPTY) {
                // Despawn any shulkers and remove the tile
                column.despawnShulkers(shulkerCache);
                columns.remove(column.key);
            } else {
                // Spawn / move the shulkers for the tile
                column.updateShulkers(shulkerCache);
            }
        });
    }

    public void addFloorTile(CollisionSurface surface, int x, int z, CollisionFloorTileShape shape) {
        final long key = MathUtil.longHashToLong(x, z);
        columns.computeIfAbsent(key, k -> new TileColumn(x, z, key, changedColumns))
                .add(surface, shape);
    }

    public void removeFloorTile(CollisionSurface surface, int x, int z) {
        long key = MathUtil.longHashToLong(x, z);
        TileColumn column = columns.get(key);
        if (column != null) {
            column.remove(surface);
        }
    }

    /**
     * Iterates all spawned shulkers using absolute coordinates
     *
     * @param minX Minimum x coordinate (inclusive)
     * @param minY Minimum y coordinate (inclusive)
     * @param minZ Minimum z coordinate (inclusive)
     * @param maxX Maximum x coordinate (inclusive)
     * @param maxY Maximum y coordinate (inclusive)
     * @param maxZ Maximum z coordinate (inclusive)
     * @param action to perform on each shulker that is within the specified bounds
     */
    public void forAllShulkers(int minX, int minY, int minZ, int maxX, int maxY, int maxZ, Consumer<? super Shulker> action) {
        double shulkerMinY = (double) minY;
        double shulkerMaxY = (double) maxY + 1.0;

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                long key = MathUtil.longHashToLong(x, z);
                TileColumn column = columns.get(key);
                if (column != null) {
                    for (Shulker shulker : column.shulkers) {
                        if (shulker.y >= shulkerMinY && shulker.y <= shulkerMaxY) {
                            action.accept(shulker);
                        }
                    }
                }
            }
        }
    }

    /**
     * All information tracked for a single x/z block column.
     */
    private static final class TileColumn {
        public final int tile_x, tile_z;
        public final long key;
        public final FastTrackedUpdateSet.Tracker<TileColumn> tracker;
        public TileColumnShapes shapes = TileColumnShapes.EMPTY;
        private List<Shulker> shulkers = Collections.emptyList();

        public TileColumn(int x, int z, long key, FastTrackedUpdateSet<TileColumn> changedColumns) {
            this.tile_x = x;
            this.tile_z = z;
            this.key = key;
            this.tracker = changedColumns.track(this);
        }

        public boolean isWalkingOn(double x, double y, double z) {
            for (Shulker shulker : shulkers) {
                AABBHandle bbox = shulker.getBoundingBox();
                if ( (x + PLAYER_HALF_WIDTH) < bbox.getMinX()
                        || (x - PLAYER_HALF_WIDTH) > bbox.getMaxX()
                        || (z + PLAYER_HALF_WIDTH) < bbox.getMinZ()
                        || (z - PLAYER_HALF_WIDTH) > bbox.getMaxZ()
                ) {
                    continue;
                }

                if (y >= (bbox.getMinY() + 0.5) && y <= (bbox.getMaxY() + FLOOR_WALK_THRESHOLD)) {
                    return true;
                }
            }

            return false;
        }

        public void notifyChanged() {
            tracker.set(true);
        }

        public void add(CollisionSurface surface, CollisionFloorTileShape shape) {
            this.shapes = this.shapes.add(this, surface, shape);
        }

        public void remove(CollisionSurface surface) {
            this.shapes = this.shapes.remove(this, surface);
        }

        public void cleanupClearedTiles() {
            this.shapes = this.shapes.cleanupClearedTiles(this);
        }

        public void despawnShulkers(ShulkerTracker shulkerCache) {
            if (!shulkers.isEmpty()) {
                for (Shulker shulker : shulkers) {
                    shulkerCache.destroy(shulker);
                }
                shulkers = Collections.emptyList();
            }
        }

        public void updateShulkers(ShulkerTracker shulkerCache) {
            CollisionFloorTileShape shape = shapes.getShape();
            int requestedCount = shape.shulkerCount();
            int currentCount = shulkers.size();

            if (shulkers.isEmpty()) {
                shulkers = new ArrayList<>(4);
            }

            // If not enough shulkers, add more
            // Give them an initial position that makes them unfavored for selecting
            while (requestedCount > currentCount) {
                Shulker shulker = shulkerCache.spawn(BlockFace.UP, CartAttachmentPlatform.Color.DEFAULT);
                shulker.x = Double.NaN;
                shulker.y = -Double.MAX_VALUE;
                shulker.z = Double.NaN;
                shulker.invalidateBoundingBox();
                shulkers.add(shulker);
                ++currentCount;
            }

            // Go by all positions that must be represented by a shulker and find the best-fit shulker,
            // and update it.
            shape.forEachShulker(tile_x, tile_z, (x, y, z) -> {
                Shulker bestShulker = null;
                for (Shulker shulker : shulkers) {
                    if (shulker.picked) {
                        continue;
                    }

                    // Right away pick a shulker that has the same x/z
                    if (shulker.x == x && shulker.z == z) {
                        shulker.y = y;
                        shulker.picked = true;
                        return;
                    }

                    if (bestShulker == null || (shulker.y <= y && shulker.y > bestShulker.y)) {
                        bestShulker = shulker;
                    }
                }
                if (bestShulker == null) {
                    throw new IllegalStateException("Not enough shulkers");
                }

                bestShulker.picked = true;
                bestShulker.x = x;
                bestShulker.y = y;
                bestShulker.z = z;
                bestShulker.invalidateBoundingBox();
            });

            // If there are more shulkers than we need, despawn the non-picked ones
            // Reset picked back to false for all shulkers for next update
            for (Iterator<Shulker> iter = this.shulkers.iterator(); iter.hasNext();) {
                Shulker shulker = iter.next();
                if (shulker.picked) {
                    shulker.picked = false; // Reset for next time
                    shulker.updateShulkerColor(shapes.getShulkerColor());
                    shulker.scheduleMovement(); // Sync position later (if not spawned)
                } else {
                    shulkerCache.destroy(shulker);
                    iter.remove();
                }
            }
        }
    }

    /**
     * A collection of {@link CollisionFloorTileShape} values tracked for a single vertical column.
     * Automatically handles the merging of these shapes into a single "top" shape.
     */
    private interface TileColumnShapes {
        TileColumnShapes EMPTY = new TileColumnShapes() {
            @Override
            public CollisionFloorTileShape getShape() {
                throw new IllegalStateException("There are no tiles at this column");
            }

            @Override
            public CollisionSurface getSurface() {
                return null;
            }

            @Override
            public CollisionSurfaceMaterial getSurfaceMaterial() {
                return CollisionSurfaceMaterial.AIR;
            }

            @Override
            public CartAttachmentPlatform.Color getShulkerColor() {
                return CartAttachmentPlatform.Color.DEFAULT;
            }

            @Override
            public TileColumnShapes cleanupClearedTiles(TileColumn column) {
                return this;
            }

            @Override
            public TileColumnShapes remove(TileColumn column, CollisionSurface surface) {
                return this;
            }

            @Override
            public TileColumnShapes add(TileColumn column, CollisionSurface surface, CollisionFloorTileShape shape) {
                column.notifyChanged();
                return new SingleTileColumn(surface, shape);
            }
        };

        /**
         * Gets the top-most (merged) shape active for this column.
         * This is what the player will actually see / walk on.
         *
         * @return top merged CollisionFloorTileShape
         */
        CollisionFloorTileShape getShape();

        /**
         * Gets the top-most surface active for this column.
         *
         * @return top-most CollisionSurface
         */
        CollisionSurface getSurface();

        /**
         * Gets the surface material the floor is made of
         *
         * @return CollisionSurfaceMaterial
         */
        CollisionSurfaceMaterial getSurfaceMaterial();

        /**
         * Gets the color shulker box the floor spawns as
         *
         * @return Shulker box color
         */
        CartAttachmentPlatform.Color getShulkerColor();

        /**
         * Removes tile shapes tied to surfaces that have been cleared,
         * but no new shape was added.
         *
         * @param column The owning TileColumn (to notify of changes)
         * @return Updated tile column, or same instance if this one
         *         was mutated / no shape for this view existed.
         */
        TileColumnShapes cleanupClearedTiles(TileColumn column);

        /**
         * Removes the shape that was set using a particular view
         *
         * @param column The owning TileColumn (to notify of changes)
         * @param surface CollisionSurface owner
         * @return Updated tile column, or same instance if this one
         *         was mutated / no shape for this view existed.
         */
        TileColumnShapes remove(TileColumn column, CollisionSurface surface);

        /**
         * Adds or sets a shape for a particular view
         *
         * @param column The owning TileColumn (to notify of changes)
         * @param surface CollisionSurface owner
         * @param shape Shape to set (not null)
         * @return Updated tile column, or same instance if this shape
         *         was already stored and was simply updated.
         */
        TileColumnShapes add(TileColumn column, CollisionSurface surface, CollisionFloorTileShape shape);
    }

    private static final class SingleTileColumn extends ShapeSlot implements TileColumnShapes {

        public SingleTileColumn(ShapeSlot slot) {
            super(slot);
        }

        public SingleTileColumn(CollisionSurface surface, CollisionFloorTileShape shape) {
            super(surface, shape);
        }

        @Override
        public CollisionFloorTileShape getShape() {
            return shape;
        }

        @Override
        public CollisionSurface getSurface() {
            return surface;
        }

        @Override
        public CollisionSurfaceMaterial getSurfaceMaterial() {
            return surface.getMaterial();
        }

        @Override
        public CartAttachmentPlatform.Color getShulkerColor() {
            return surface.getShulkerColor();
        }

        @Override
        public TileColumnShapes cleanupClearedTiles(TileColumn column) {
            if (this.isClearedFromSurface()) {
                column.notifyChanged();
                return TileColumnShapes.EMPTY;
            } else {
                return this;
            }
        }

        @Override
        public TileColumnShapes remove(TileColumn column, CollisionSurface surface) {
            if (surface == this.surface) {
                column.notifyChanged();
                return TileColumnShapes.EMPTY;
            } else {
                return this;
            }
        }

        @Override
        public TileColumnShapes add(TileColumn column, CollisionSurface surface, CollisionFloorTileShape shape) {
            if (surface == this.surface) {
                boolean changed = this.updateShapeAndColor(shape, surface.getShulkerColor());
                if (changed) {
                    column.notifyChanged();
                }
                return this;
            } else {
                return new MultiTileColumn(this).add(column, surface, shape);
            }
        }
    }

    private static final class MultiTileColumn implements TileColumnShapes {
        private final List<ShapeSlot> slots = new ArrayList<>(5);
        private CollisionFloorTileShape combinedShape = null;

        public MultiTileColumn(SingleTileColumn existing) {
            this.slots.add(new ShapeSlot(existing));
        }

        @Override
        public CollisionFloorTileShape getShape() {
            CollisionFloorTileShape combinedShape = this.combinedShape;
            if (combinedShape == null) {
                // Re-sort the slots from highest to lowest
                Collections.sort(this.slots);

                // Iterate all the tiles and merge into the combined shape while
                // the shape's min/max range is within the combined shape's range.
                Iterator<ShapeSlot> iter = this.slots.iterator();
                combinedShape = iter.next().shape;
                while (iter.hasNext()) {
                    CollisionFloorTileShape newShape = iter.next().shape;
                    if (newShape.getMaxY() > combinedShape.getMinY()) {
                        combinedShape = combinedShape.mergeWith(newShape);
                    } else {
                        break; // Tiles are too low, no merging will occur anymore
                    }
                }

                this.combinedShape = combinedShape;
            }
            return combinedShape;
        }

        @Override
        public CollisionSurface getSurface() {
            getShape();
            return slots.isEmpty() ? null : slots.get(0).surface;
        }

        @Override
        public CollisionSurfaceMaterial getSurfaceMaterial() {
            getShape();
            return slots.isEmpty() ? CollisionSurfaceMaterial.AIR : slots.get(0).surface.getMaterial();
        }

        @Override
        public CartAttachmentPlatform.Color getShulkerColor() {
            getShape();
            return slots.isEmpty() ? CartAttachmentPlatform.Color.DEFAULT : slots.get(0).shulkerColor;
        }

        @Override
        public TileColumnShapes cleanupClearedTiles(TileColumn column) {
            return remove(column, ShapeSlot::isClearedFromSurface);
        }

        @Override
        public TileColumnShapes remove(TileColumn column, CollisionSurface surface) {
            return remove(column, s -> s.surface == surface);
        }

        private TileColumnShapes remove(TileColumn column, Predicate<ShapeSlot> predicate) {
            if (!slots.removeIf(predicate)) {
                return this;
            }

            this.combinedShape = null;
            column.notifyChanged();
            int remainingSize = slots.size();
            if (remainingSize == 1) {
                return new SingleTileColumn(slots.get(0));
            } else if (remainingSize == 0) {
                return TileColumnShapes.EMPTY;
            } else {
                return this;
            }
        }

        @Override
        public TileColumnShapes add(TileColumn column, CollisionSurface surface, CollisionFloorTileShape shape) {
            // Update existing
            for (ShapeSlot slot : slots) {
                if (slot.surface == surface) {
                    boolean changed = slot.updateShapeAndColor(shape, surface.getShulkerColor());
                    if (changed) {
                        combinedShape = null;
                        column.notifyChanged();
                    }
                    return this;
                }
            }

            // Add a new slot
            combinedShape = null;
            slots.add(new ShapeSlot(surface, shape));
            column.notifyChanged();
            return this;
        }
    }

    /**
     * A single shape set by a single floor view.
     */
    private static class ShapeSlot implements Comparable<ShapeSlot> {
        public final CollisionSurface surface;
        public CartAttachmentPlatform.Color shulkerColor;
        public CollisionFloorTileShape shape;
        public int token;

        public ShapeSlot(ShapeSlot copy) {
            this.surface = copy.surface;
            this.shulkerColor = copy.shulkerColor;
            this.shape = copy.shape;
            this.token = copy.token;
        }

        public ShapeSlot(CollisionSurface surface, CollisionFloorTileShape shape) {
            this.surface = surface;
            this.shulkerColor = surface.getShulkerColor();
            this.shape = shape;
            this.token = surface.getUpdateCounter();
        }

        protected boolean isClearedFromSurface() {
            return this.token != surface.getUpdateCounter();
        }

        protected boolean updateShapeAndColor(CollisionFloorTileShape shape, CartAttachmentPlatform.Color shulkerColor) {
            boolean changed = !this.shape.equals(shape) || this.shulkerColor != shulkerColor;
            this.shape = shape;
            this.shulkerColor = shulkerColor;
            this.token = this.surface.getUpdateCounter();
            return changed;
        }

        @Override
        public int compareTo(CollisionFloorTileGrid.ShapeSlot shapeSlot) {
            return this.shape.compareTo(shapeSlot.shape);
        }
    }
}
