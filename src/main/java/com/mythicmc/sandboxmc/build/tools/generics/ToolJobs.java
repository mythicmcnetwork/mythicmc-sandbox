package com.mythicmc.sandboxmc.build.tools.generics;

import com.mythicmc.sandboxmc.build.history.builtin.ReadVolumeChange;
import com.mythicmc.sandboxmc.build.jobs.BlocksJob;
import com.mythicmc.sandboxmc.build.jobs.BlocksJobQueue;
import com.mythicmc.sandboxmc.build.jobs.BlocksWork;
import com.mythicmc.sandboxmc.build.jobs.work.pasting.Pasting;
import com.mythicmc.sandboxmc.build.jobs.work.pasting.PastingWork;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.build.support.Axis;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.click.ToolClick;
import com.mythicmc.sandboxmc.build.tools.click.impl.BlockToolClick;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.instance.block.Block;


public final class ToolJobs {
    private ToolJobs() {
    }

    public static boolean run(BuildPlayer player, CreativeToolType type, String name, BlocksWork work) {
        BlocksJobQueue queue = new BlocksJobQueue(player.getInstance(), 1);
        BlocksJob job = queue.trySubmit(name, type, player, work);
        if (job == null) {
            return false;
        }
        drain(queue, job);
        return !job.wasCancelled();
    }

    public static boolean paste(BuildPlayer player, CreativeToolType type, ReadVolumeChange read, Point start) {
        Pasting pasting = new Pasting(
                read.getVolume(),
                player.computeMaskLookup(),
                start,
                Vec.ZERO,
                com.mythicmc.sandboxmc.build.tools.impl.copypaste.settings.ClipRotation.ZERO,
                new com.mythicmc.sandboxmc.build.tools.impl.copypaste.settings.ClipFlip(false, false, false),
                true,
                true,
                false
        );
        return run(player, type, Strings.text("build.tools.generics.tool-jobs.paste-selection"), new PastingWork(player.getInstance(), pasting));
    }

    public static Point target(BuildPlayer player, ToolClick click) {
        if (click instanceof BlockToolClick blockClick) {
            return blockClick.blockPosition();
        }
        return player.getSnipe().computeTarget();
    }

    public static BoundingBox centered(Point center, int radiusX, int radiusY, int radiusZ) {
        Vec start = center.asVec().sub(radiusX, radiusY, radiusZ).apply(Vec.Operator.FLOOR);
        return new BoundingBox(radiusX * 2 + 1, radiusY * 2 + 1, radiusZ * 2 + 1, start);
    }

    public static CreativePattern stonePattern() {
        return new SingleBlockPattern(Block.STONE);
    }

    public static int dimension(BoundingBox box, Axis axis) {
        return switch (axis) {
            case X -> (int) Math.round(box.width());
            case Y -> (int) Math.round(box.height());
            case Z -> (int) Math.round(box.depth());
        };
    }

    private static void drain(BlocksJobQueue queue, BlocksJob job) {
        while (!job.isEnded()) {
            queue.tick();
        }
    }
}
