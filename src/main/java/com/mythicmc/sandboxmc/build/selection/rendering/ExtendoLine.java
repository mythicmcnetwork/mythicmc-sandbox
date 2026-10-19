package com.mythicmc.sandboxmc.build.selection.rendering;

import com.mythicmc.sandboxmc.build.support.CardinalDirection;
import net.minestom.server.color.Color;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.metadata.display.BlockDisplayMeta;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.IntStream;

public class ExtendoLine {
    public static final double PARTS_THICKNESS = 1.0 / 16;
    private static final double MAX_PART_LENGTH = 3 * 16;

    private final Instance instance;
    private final CardinalDirection direction;
    private final List<Entity> displayEntities;

    // What each entity was last told to be, so adjust can skip anything that has not moved or resized.
    // Same size and order as displayEntities; a null slot means "never written, always send".
    private final List<Part> appliedParts;
    private @Nullable Boolean appliedInterpolation;

    // When set, every part of the line is visible to this player only.
    private final @Nullable Player owner;

    public static final Color DEFAULT_GLOW_COLOR = new Color(249, 247, 246);

    private ExtendoLine(Instance instance, CardinalDirection direction, List<Entity> displayEntities,
                        List<Part> spawnedParts, @Nullable Player owner) {
        this.instance = instance;
        this.direction = direction;
        this.displayEntities = new ArrayList<>(displayEntities);
        this.appliedParts = new ArrayList<>(spawnedParts);
        this.owner = owner;
    }

    /**
     * Re-lays the line, writing only what differs from what the client was last told. MetadataHolder and
     * Entity#teleport do not de-duplicate, so redundant calls re-arm the client's interpolation every tick and
     * the preview jitters.
     */
    public void adjust(Point start, double length, boolean interpolate) {
        List<Part> parts = computeParts(start, direction, length);
        if (parts.size() < displayEntities.size()) {
            List<Entity> toRemove = displayEntities.subList(parts.size(), displayEntities.size());
            toRemove.forEach(Entity::remove);
            toRemove.clear();
            appliedParts.subList(parts.size(), appliedParts.size()).clear();
        }

        int missing = parts.size() - displayEntities.size();
        IntStream.range(0, missing).mapToObj(_ -> {
            Entity entity = createEntity(owner);
            entity.setInstance(instance);
            reveal(entity);
            return entity;
        }).forEach(entity -> {
            displayEntities.add(entity);
            appliedParts.add(null);
        });

        boolean interpolationChanged = !Boolean.valueOf(interpolate).equals(appliedInterpolation);
        for (int i = 0; i < parts.size(); ++i) {
            Part part = parts.get(i);
            Part applied = appliedParts.get(i);
            if (applied != null && applied.equals(part) && !interpolationChanged) {
                continue;
            }

            Entity entity = displayEntities.get(i);
            if (applied == null || !applied.scale.equals(part.scale) || interpolationChanged) {
                BlockDisplayMeta meta = (BlockDisplayMeta) entity.getEntityMeta();
                meta.setNotifyAboutChanges(false);
                meta.setScale(part.scale);
                if (interpolate) {
                    // Re-armed with the scale, so the client starts this stretch of the animation now.
                    meta.setTransformationInterpolationStartDelta(0);
                    meta.setPosRotInterpolationDuration(1);
                    meta.setTransformationInterpolationDuration(1);
                } else {
                    meta.setPosRotInterpolationDuration(0);
                    meta.setTransformationInterpolationDuration(0);
                }
                meta.setNotifyAboutChanges(true);
            }
            if (applied == null || !applied.startPos.equals(part.startPos)) {
                entity.teleport(part.startPos.asPos());
            }
            appliedParts.set(i, part);
        }
        this.appliedInterpolation = interpolate;
    }

    public void remove() {
        displayEntities.forEach(Entity::remove);
        displayEntities.clear();
        appliedParts.clear();
    }

    public void editMeta(Consumer<BlockDisplayMeta> editor) {
        displayEntities.forEach(entity -> {
            BlockDisplayMeta meta = (BlockDisplayMeta) entity.getEntityMeta();
            meta.setNotifyAboutChanges(false);
            try {
                editor.accept(meta);
            } finally {
                meta.setNotifyAboutChanges(true);
            }
        });
    }

    private static List<Part> computeParts(Point start, CardinalDirection direction, double length) {
        int partsCount = (int) Math.ceil(length / MAX_PART_LENGTH);
        List<Part> parts = new ArrayList<>(partsCount);
        for (int i = 0; i < partsCount; ++i) {
            // Not `length % MAX_PART_LENGTH`: an edge exactly 48, 96, ... blocks long has no remainder,
            // so the last part came out zero-length and that stretch of the outline went missing.
            double partLength = Math.min(MAX_PART_LENGTH, length - i * MAX_PART_LENGTH);
            Vec partScale = direction.zerosAsOne().mul(PARTS_THICKNESS)
                    .add(direction.mul(partLength));
            Vec partStart = direction.mul(i * MAX_PART_LENGTH)
                    .add(start)
                    .sub(direction.zerosAsOne().mul(PARTS_THICKNESS / 2));
            parts.add(new Part(partStart, partScale));
        }
        return parts;
    }

    public static ExtendoLine spawn(Instance instance, Point start, CardinalDirection direction, double length) {
        return spawn(instance, start, direction, length, null);
    }

    public static ExtendoLine spawn(Instance instance, Point start, CardinalDirection direction, double length, @Nullable Player owner) {
        List<Part> parts = computeParts(start, direction, length);
        List<Entity> entities = parts.stream().map(part -> {
            Entity entity = createEntity(owner);
            BlockDisplayMeta meta = (BlockDisplayMeta) entity.getEntityMeta();
            meta.setScale(part.scale);
            meta.setTransformationInterpolationStartDelta(0);

            entity.setInstance(instance, part.startPos);
            if (owner != null) {
                entity.addViewer(owner);
            }
            return entity;
        }).toList();
        return new ExtendoLine(instance, direction, entities, parts, owner);
    }

    private void reveal(Entity entity) {
        if (owner != null) {
            entity.addViewer(owner);
        }
    }

    private static Entity createEntity(@Nullable Player owner) {
        Entity entity = new Entity(EntityType.BLOCK_DISPLAY);
        entity.setNoGravity(true);
        // Disable auto viewing before the instance is set so nearby players are never added.
        if (owner != null) {
            entity.setAutoViewable(false);
        }

        BlockDisplayMeta meta = (BlockDisplayMeta) entity.getEntityMeta();
        meta.setBlockState(Block.GRAY_CONCRETE);

        meta.setHasGlowingEffect(true);
        meta.setGlowColorOverride(DEFAULT_GLOW_COLOR.asRGB());

        return entity;
    }

    private record Part(Vec startPos, Vec scale) {}
}
