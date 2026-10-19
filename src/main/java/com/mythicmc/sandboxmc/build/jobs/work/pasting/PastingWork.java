package com.mythicmc.sandboxmc.build.jobs.work.pasting;

import com.mythicmc.sandboxmc.build.support.ChunkReads;
import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.blockchange.MultiBlockChange;
import com.mythicmc.sandboxmc.build.blocks.transforms.BlockTransformer;
import com.mythicmc.sandboxmc.build.blocks.transforms.FlipTransform;
import com.mythicmc.sandboxmc.build.blocks.transforms.RotationTransform;
import com.mythicmc.sandboxmc.build.blockvolume.BlockVolume;
import com.mythicmc.sandboxmc.build.blockvolume.BlockVolumeBuilder;
import com.mythicmc.sandboxmc.build.blockvolume.iterator.VolumeIterator;
import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.builtin.ApplyVolumeChange;
import com.mythicmc.sandboxmc.build.jobs.BlocksWork;
import com.mythicmc.sandboxmc.build.support.BoundingBoxUtils;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.settings.ClipFlip;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.settings.ClipRotation;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.world.DimensionType;
import org.joml.Matrix4f;

import java.util.Set;
import java.util.function.BooleanSupplier;

import static com.mythicmc.sandboxmc.build.support.joml.JomlUtils.threef;
import static com.mythicmc.sandboxmc.build.support.joml.JomlUtils.unthreef;

public class PastingWork implements BlocksWork {
    private final Instance instance;
    private final Pasting settings;

    private final BlockVolume volume;
    private final Vec dimensions;

    private final VolumeIterator iterator;
    private int iteratedBlocks = 0;

    private final Vec start;
    private final Vec cuboidStart;

    private final ClipRotation rotation;
    private final Vec rotationPivot;

    private final ClipFlip flip;

    private final BlockVolumeBuilder before = new BlockVolumeBuilder();
    private final BlockVolumeBuilder after = new BlockVolumeBuilder();

    private boolean outOfBounds = false;

    public PastingWork(Instance instance, Pasting pasting) {
        this.instance = instance;
        this.settings = pasting;
        this.volume = pasting.volume();
        this.dimensions = BoundingBoxUtils.dimensions(volume.toCuboid());
        this.start = pasting.start().asVec();

        this.rotationPivot = pasting.rotationPivot();
        this.rotation = pasting.rotation();

        this.flip = pasting.flip();

        this.iterator = volume.iterator();

        this.cuboidStart = volume.toCuboid().relativeStart();
    }

    @Override
    public boolean work(BooleanSupplier greenFlag) {
        MultiBlockChange multi = new MultiBlockChange(instance);
        try {
            RotationTransform rotTransform = rotation.toTransform();
            Set<FlipTransform> flipTransforms = flip.toTransforms();

            Matrix4f matrix = rotation.rotatedMatrixAroundOrigin(rotationPivot, false);
            while (iterator.hasNext()) {
                if (!greenFlag.getAsBoolean()) return false;
                iterator.next((x, y, z, block) -> {
                    ++iteratedBlocks;
                    if (settings.ignorePasteAir() && block.isAir()) {
                        return;
                    }

                    Vec pointInVolume = new Vec(x, y, z).sub(cuboidStart);
                    pointInVolume = flipPosition(pointInVolume);
                    Vec pointInWorld = pointInVolume.add(start).add(0.5, 0.5, 0.5);
                    pointInWorld = unthreef(matrix.transformPosition(threef(pointInWorld)));

                    if (isOutOfBounds(pointInWorld)) {
                        outOfBounds = true;
                        return;
                    }

                    if (!settings.ignoreMasks() && settings.mask() != null
                            && settings.mask().isIgnored(instance, pointInWorld, ChunkReads.block(instance, pointInWorld))) {
                        return;
                    }

                    Block placed = block;
                    if (settings.transformProperties()) {
                        BlockTransformer transformer = PasteBlockTransformers.getTransformer(placed);
                        if (transformer != null) {
                            try {
                                for (FlipTransform flipTransform : flipTransforms) {
                                    placed = transformer.flip(placed, flipTransform);
                                }
                                placed = transformer.rotate(placed, rotTransform);
                            } catch (Throwable ignored) {
                                // Best effort: an odd property value falls back to the untransformed block.
                                placed = block;
                            }
                        }
                    }

                    before.set(pointInWorld, instance);
                    after.set(pointInWorld, placed);

                    multi.set(pointInWorld, placed);
                });
            }
            return true;
        } finally {
            multi.applyAndBroadcast();
        }
    }

    private Vec flipPosition(Vec pointInVolume) {
        if (flip.none()) {
            return pointInVolume;
        }

        double x = flip.x()
                ? dimensions.x() - 1 - pointInVolume.x()
                : pointInVolume.x();
        double z = flip.z()
                ? dimensions.z() - 1 - pointInVolume.z()
                : pointInVolume.z();

        return new Vec(x, pointInVolume.y(), z);
    }

    // Bare InstanceContainers (block-volume unit tests) fall back to a vertical dimension check.
    private boolean isOutOfBounds(Point point) {
        if (instance instanceof CreativeInstance creative) {
            return creative.isOutOfBoundsBlock(point);
        }
        DimensionType dimension = instance.getCachedDimensionType();
        return point.blockY() < dimension.minY() || point.blockY() >= dimension.minY() + dimension.height();
    }

    @Override
    public int getPlacedSoFar() {
        return iteratedBlocks;
    }

    @Override
    public int getTotalToPlace() {
        return volume.count();
    }

    @Override
    public BoundingBox getBoundingBox() {
        return volume.toCuboid().withOffset(start); // this is a bug because it's not being rotated
    }

    @Override
    public boolean hadOutOfBounds() {
        return outOfBounds;
    }

    @Override
    public Change getChange() {
        return new ApplyVolumeChange(before.build(), after.build());
    }
}
