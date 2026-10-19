package com.mythicmc.sandboxmc.decoration;

import net.kyori.adventure.key.Key;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.metadata.other.PaintingVariant;
import net.minestom.server.entity.metadata.other.PaintingVariantTags;
import net.minestom.server.instance.Instance;
import net.minestom.server.registry.DynamicRegistry;
import net.minestom.server.registry.RegistryKey;
import net.minestom.server.registry.RegistryTag;
import net.minestom.server.utils.Direction;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * A hanging's position is the picture centre pushed onto the wall face, not the anchor block's centre. "Right" is the
 * counter-clockwise rotation of the facing; getting it backwards mirrors multi-block paintings (pinned by a test).
 */
public final class Hangings {

    /** Vanilla's 0.46875: the art stands slightly proud of the wall so it never z-fights. */
    private static final double PLANE = 0.46875;

    private static final double THICKNESS = 0.0625;

    private static volatile List<RegistryKey<PaintingVariant>> placeable;

    private Hangings() {
    }

    public static boolean isHanging(Entity entity) {
        return entity instanceof Painting || entity instanceof ItemFrame;
    }

    /** Vertical facings answer north; callers multiply by a zero offset (only 1x1 item frames face up or down). */
    public static Direction right(Direction facing) {
        return switch (facing) {
            case NORTH -> Direction.WEST;
            case WEST -> Direction.SOUTH;
            case SOUTH -> Direction.EAST;
            case EAST -> Direction.NORTH;
            default -> Direction.NORTH;
        };
    }

    public static Pos position(BlockVec anchor, Direction facing, int width, int height) {
        Direction right = right(facing);
        double alongWidth = centreOffset(width);
        double alongHeight = centreOffset(height);
        double x = anchor.blockX() + 0.5 - facing.normalX() * PLANE + right.normalX() * alongWidth;
        double y = anchor.blockY() + 0.5 - facing.normalY() * PLANE + alongHeight;
        double z = anchor.blockZ() + 0.5 - facing.normalZ() * PLANE + right.normalZ() * alongWidth;
        return new Pos(x, y, z, yaw(facing), pitch(facing));
    }

    private static double centreOffset(int size) {
        return size % 2 == 0 ? 0.5 : 0.0;
    }

    public static float yaw(Direction facing) {
        return switch (facing) {
            case SOUTH -> 0f;
            case WEST -> 90f;
            case NORTH -> 180f;
            case EAST -> 270f;
            default -> 0f;
        };
    }

    public static float pitch(Direction facing) {
        return switch (facing) {
            case UP -> -90f;
            case DOWN -> 90f;
            default -> 0f;
        };
    }

    public static List<BlockVec> cells(BlockVec anchor, Direction facing, int width, int height) {
        Direction right = right(facing);
        int firstColumn = -((width - 1) / 2);
        int firstRow = -((height - 1) / 2);
        List<BlockVec> out = new ArrayList<>(width * height);
        for (int column = 0; column < width; column++) {
            for (int row = 0; row < height; row++) {
                int across = firstColumn + column;
                out.add(new BlockVec(
                        anchor.blockX() + right.normalX() * across,
                        anchor.blockY() + firstRow + row,
                        anchor.blockZ() + right.normalZ() * across));
            }
        }
        return out;
    }

    public static boolean fits(Instance instance, BlockVec anchor, Direction facing, int width, int height) {
        for (BlockVec cell : cells(anchor, facing, width, height)) {
            if (instance.getBlock(cell).solid()) {
                return false;
            }
            BlockVec wall = new BlockVec(
                    cell.blockX() - facing.normalX(),
                    cell.blockY() - facing.normalY(),
                    cell.blockZ() - facing.normalZ());
            if (!instance.getBlock(wall).solid()) {
                return false;
            }
        }
        return true;
    }

    /**
     * A box, not a set of blocks: hangings on opposite faces of a one-block gap share it without touching, while
     * perpendicular faces clip at the corner.
     */
    public static double[] box(BlockVec anchor, Direction facing, int width, int height) {
        double minX = Double.POSITIVE_INFINITY, minY = Double.POSITIVE_INFINITY, minZ = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY, maxY = Double.NEGATIVE_INFINITY, maxZ = Double.NEGATIVE_INFINITY;
        for (BlockVec cell : cells(anchor, facing, width, height)) {
            minX = Math.min(minX, cell.blockX());
            minY = Math.min(minY, cell.blockY());
            minZ = Math.min(minZ, cell.blockZ());
            maxX = Math.max(maxX, cell.blockX() + 1.0);
            maxY = Math.max(maxY, cell.blockY() + 1.0);
            maxZ = Math.max(maxZ, cell.blockZ() + 1.0);
        }
        // A west-facing painting sits against the block's east edge.
        if (facing.normalX() != 0) {
            if (facing.positive()) {
                maxX = minX + THICKNESS;
            } else {
                minX = maxX - THICKNESS;
            }
        } else if (facing.normalY() != 0) {
            if (facing.positive()) {
                maxY = minY + THICKNESS;
            } else {
                minY = maxY - THICKNESS;
            }
        } else {
            if (facing.positive()) {
                maxZ = minZ + THICKNESS;
            } else {
                minZ = maxZ - THICKNESS;
            }
        }
        return new double[]{minX, minY, minZ, maxX, maxY, maxZ};
    }

    private static boolean overlaps(double[] a, double[] b) {
        return a[0] < b[3] && b[0] < a[3]
                && a[1] < b[4] && b[1] < a[4]
                && a[2] < b[5] && b[2] < a[5];
    }

    public static boolean blocked(Instance instance, BlockVec anchor, Direction facing, int width, int height) {
        double[] wanted = box(anchor, facing, width, height);
        for (Entity entity : instance.getEntities()) {
            double[] other;
            if (entity instanceof Painting painting) {
                other = box(painting.anchor(), painting.facing(), painting.width(), painting.height());
            } else if (entity instanceof ItemFrame frame) {
                other = box(frame.anchor(), frame.facing(), 1, 1);
            } else {
                continue;
            }
            if (overlaps(wanted, other)) {
                return true;
            }
        }
        return false;
    }

    public static PaintingVariant variant(RegistryKey<PaintingVariant> key) {
        return key.resolve(registry());
    }

    /** Null when this build has no such painting; the plot load drops that row. */
    public static RegistryKey<PaintingVariant> variantKey(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        try {
            return registry().getKey(Key.key(name));
        } catch (RuntimeException malformed) {
            return null;
        }
    }

    private static DynamicRegistry<PaintingVariant> registry() {
        return MinecraftServer.process().paintingVariant();
    }

    public static List<RegistryKey<PaintingVariant>> placeableVariants() {
        List<RegistryKey<PaintingVariant>> cached = placeable;
        if (cached != null) {
            return cached;
        }
        DynamicRegistry<PaintingVariant> registry = registry();
        RegistryTag<PaintingVariant> tag = registry.getTag(PaintingVariantTags.PLACEABLE);
        List<RegistryKey<PaintingVariant>> out = new ArrayList<>();
        for (RegistryKey<PaintingVariant> key : registry.keys()) {
            if (tag == null || tag.size() == 0 || tag.contains(key)) {
                out.add(key);
            }
        }
        placeable = List.copyOf(out);
        return placeable;
    }

    public static RegistryKey<PaintingVariant> pickVariant(Instance instance, BlockVec anchor, Direction facing) {
        List<RegistryKey<PaintingVariant>> best = new ArrayList<>();
        int bestArea = 0;
        for (RegistryKey<PaintingVariant> key : placeableVariants()) {
            PaintingVariant value = variant(key);
            if (value == null) {
                continue;
            }
            int width = Math.max(1, value.width());
            int height = Math.max(1, value.height());
            if (!fits(instance, anchor, facing, width, height)
                    || blocked(instance, anchor, facing, width, height)) {
                continue;
            }
            int area = width * height;
            if (area > bestArea) {
                bestArea = area;
                best.clear();
            }
            if (area == bestArea) {
                best.add(key);
            }
        }
        return best.isEmpty() ? null : best.get(ThreadLocalRandom.current().nextInt(best.size()));
    }
}
