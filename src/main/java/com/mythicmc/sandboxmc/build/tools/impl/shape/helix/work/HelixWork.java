package com.mythicmc.sandboxmc.build.tools.impl.shape.helix.work;

import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.builtin.ApplyVolumeChange;
import com.mythicmc.sandboxmc.build.jobs.work.CuboidWork;
import com.mythicmc.sandboxmc.build.blockvolume.BlockVolumeBuilder;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import org.joml.Quaterniond;
import org.joml.Vector3d;

public class HelixWork extends CuboidWork {
    private final HelixGenSettings settings;
    private final BlockVolumeBuilder after = new BlockVolumeBuilder();

    private final double baseX;
    private final double baseY;
    private final double baseZ;
    private final double radius;
    private final double stretch;
    private final double height;
    private final double cosPitch;
    private final double reachSq;
    // Turns world offsets into the helix's own frame, where its axis is +y. Null when it already points up.
    private final Quaterniond toLocal;

    public HelixWork(CreativeInstance instance, HelixGenSettings settings) {
        super(instance, settings.computeBoundingBox());
        this.settings = settings;
        this.baseX = settings.base().blockX();
        this.baseY = settings.base().blockY();
        this.baseZ = settings.base().blockZ();
        this.radius = settings.radius();
        this.stretch = settings.stretch();
        this.height = settings.height();
        double circumference = 2 * Math.PI * radius;
        this.cosPitch = circumference / Math.hypot(circumference, stretch);
        double reach = settings.reach();
        this.reachSq = reach * reach;
        Vec axis = HelixGenSettings.unitAxis(settings.axis());
        this.toLocal = axis.y() > 1 - 1.0e-9 ? null
                : new Quaterniond().rotationTo(axis.x(), axis.y(), axis.z(), 0, 1, 0);
    }

    @Override
    protected Block compute(Instance instance, Point blockPos, Block existing) {
        if (strandDistSq(blockPos) > reachSq) {
            return existing;
        }
        if (settings.mask().isIgnored(instance, blockPos, existing)) {
            return existing;
        }
        return settings.pattern().computeBlock(instance, blockPos, patternContext);
    }

    /**
     * Squared distance from the helix strand, approximated: radial offset from the circle, plus the
     * offset along the axis to the nearest turn at this angle, scaled by the pitch so steep helices stay thin.
     */
    private double strandDistSq(Point blockPos) {
        Vector3d local = new Vector3d(blockPos.blockX() - baseX, blockPos.blockY() - baseY, blockPos.blockZ() - baseZ);
        if (toLocal != null) {
            toLocal.transform(local);
        }
        if (local.y < -0.5 || local.y >= height - 0.5) {
            return Double.MAX_VALUE;
        }
        double radial = Math.sqrt(local.x * local.x + local.z * local.z) - radius;
        double angle = Math.atan2(local.z, local.x);
        if (angle < 0) {
            angle += 2 * Math.PI;
        }
        double turnY = angle / (2 * Math.PI) * stretch;
        double vertical = (local.y - turnY) - Math.round((local.y - turnY) / stretch) * stretch;
        double along = vertical * cosPitch;
        return radial * radial + along * along;
    }

    @Override
    protected void onChange(Instance instance, Point blockPos, Block before, Block after) {
        this.after.set(blockPos, after);
    }

    @Override
    public Change getChange() {
        return new ApplyVolumeChange(before.build(), after.build());
    }
}
