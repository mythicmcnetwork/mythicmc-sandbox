package com.mythicmc.sandboxmc.core.hologram;

import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.metadata.display.AbstractDisplayMeta;
import net.minestom.server.entity.metadata.display.ItemDisplayMeta;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.ItemStack;
import net.minestom.server.timer.Task;
import net.minestom.server.timer.TaskSchedule;

/**
 * A full-bright item that spins about the vertical axis and bobs a little, the kind of icon that
 * hangs over an NPC or a prop. The server only sends a new pose every few ticks and the client
 * interpolates between them, so a spinning item costs one metadata packet per step.
 */
public final class FloatingItem {
    /** Ticks between two poses, with the client drawing the gap. */
    private static final int STEP_TICKS = 5;
    /** Radians turned per step. */
    private static final double TURN = 0.35;
    /** How far the bob travels above and below the anchor, in blocks. */
    private static final double BOB = 0.08;

    private final Entity display = new Entity(EntityType.ITEM_DISPLAY);
    private final Task task;
    private long step;

    private FloatingItem(Instance instance, Pos at, ItemStack item, float scale) {
        display.setNoGravity(true);
        display.editEntityMeta(ItemDisplayMeta.class, meta -> {
            meta.setItemStack(item);
            meta.setDisplayContext(ItemDisplayMeta.DisplayContext.GROUND);
            meta.setBillboardRenderConstraints(AbstractDisplayMeta.BillboardConstraints.FIXED);
            meta.setScale(new Vec(scale, scale, scale));
            meta.setBrightness(15, 15);
            meta.setTransformationInterpolationDuration(STEP_TICKS);
        });
        display.setInstance(instance, at);
        task = MinecraftServer.getSchedulerManager().buildTask(this::pose)
                .repeat(TaskSchedule.tick(STEP_TICKS)).schedule();
    }

    public static FloatingItem spawn(Instance instance, Pos at, ItemStack item, float scale) {
        return new FloatingItem(instance, at, item, scale);
    }

    public void teleport(Pos at) {
        display.teleport(at);
    }

    public Entity entity() {
        return display;
    }

    public void remove() {
        task.cancel();
        display.remove();
    }

    private void pose() {
        double angle = ++step * TURN;
        float[] turn = {0f, (float) Math.sin(angle / 2), 0f, (float) Math.cos(angle / 2)};
        double bob = Math.sin(step * TURN / 2) * BOB;
        display.editEntityMeta(ItemDisplayMeta.class, meta -> {
            meta.setTransformationInterpolationStartDelta(0);
            meta.setLeftRotation(turn);
            meta.setTranslation(new Vec(0, bob, 0));
        });
    }
}
