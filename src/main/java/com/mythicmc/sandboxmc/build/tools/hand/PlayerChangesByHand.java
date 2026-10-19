package com.mythicmc.sandboxmc.build.tools.hand;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.build.events.EventHandler;
import com.mythicmc.sandboxmc.build.support.CoolSound;
import com.mythicmc.sandboxmc.build.support.BoundingBoxUtils;
import com.mythicmc.sandboxmc.build.support.PointFmt;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.blockedits.byhand.CreativeBlockBrokenByHandEvent;
import com.mythicmc.sandboxmc.build.blockedits.byhand.CreativeBlockPlacedByHandEvent;
import com.mythicmc.sandboxmc.build.history.builtin.ApplyVolumeChange;
import com.mythicmc.sandboxmc.build.jobs.BlocksJobQueuedEvent;
import com.mythicmc.sandboxmc.build.blockvolume.BlockVolumeBuilder;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.support.cooldown.impl.TickCooldown;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Point;
import net.minestom.server.event.inventory.InventoryOpenEvent;
import net.minestom.server.instance.block.Block;
import net.minestom.server.sound.SoundEvent;

import java.util.HashSet;
import java.util.Set;


public class PlayerChangesByHand {
    private final BuildPlayer player;

    private BlockVolumeBuilder before = new BlockVolumeBuilder();
    private BlockVolumeBuilder after = new BlockVolumeBuilder();
    private Set<BlockVec> placed = new HashSet<>();
    private Set<BlockVec> broke = new HashSet<>();

    public static final int DEFAULT_DURATION_TICKS = 3 * 20;
    public static final double DEFAULT_DURATION_SECONDS = DEFAULT_DURATION_TICKS * 0.05;

    private TickCooldown bufferedCooldown = new TickCooldown(DEFAULT_DURATION_TICKS);

    public PlayerChangesByHand(BuildPlayer player) {
        this.player = player;
    }

    public void setBufferingTicks(int ticks) {
        this.bufferedCooldown = new TickCooldown(Math.max(2, ticks));
    }

    public void tick() {
        if (player.getAliveTicks() % 5 != 0) return;

        if (isReadyToFlush()) {
            flush();
        }
    }

    private boolean isReadyToFlush() {
        if (before.isEmpty() && after.isEmpty()) {
            return false;
        }
        return !bufferedCooldown.isOnCooldown();
    }

    public void flush() {
        if (before.isEmpty() && after.isEmpty()) {
            return;
        }
        try {
            Component text = formatChanges();

            player.addToHistory(CreativeToolType.HAND, Strings.text("build.tools.hand.player-changes-by-hand.history-label"),
                    text, new CoolSound(SoundEvent.BLOCK_MUD_PLACE),
                    new ApplyVolumeChange(before.build(), after.build()));
        } finally {
            clear();
        }
    }

    public void clear() {
        before = new BlockVolumeBuilder();
        after = new BlockVolumeBuilder();
        placed = new HashSet<>();
        broke = new HashSet<>();
        bufferedCooldown.clear();
    }

    private Component formatChanges() {
        int placedCount = placed.size();
        int brokeCount = broke.size();

        if (placedCount == 0 && brokeCount == 0) {
            return MiniText.mm(Strings.text("build.tools.hand.player-changes-by-hand.summary.unknown"));
        }

        BoundingBox cuboid = before.getCuboid();
        Point center = BoundingBoxUtils.getCenter(cuboid).asBlockVec();

        if (placedCount == 0) {
            return brokeCount == 1
                    ? MiniText.mm(Strings.text("build.tools.hand.player-changes-by-hand.summary.broke-one", "center", PointFmt.fmt10k(center)))
                    : MiniText.mm(Strings.text("build.tools.hand.player-changes-by-hand.summary.broke-many", "count", brokeCount, "center", PointFmt.fmt10k(center)));
        }
        if (brokeCount == 0) {
            return placedCount == 1
                    ? MiniText.mm(Strings.text("build.tools.hand.player-changes-by-hand.summary.placed-one", "center", PointFmt.fmt10k(center)))
                    : MiniText.mm(Strings.text("build.tools.hand.player-changes-by-hand.summary.placed-many", "count", placedCount, "center", PointFmt.fmt10k(center)));
        }

        String placedPlural = placedCount == 1
                ? Strings.text("build.tools.hand.player-changes-by-hand.unit.block")
                : Strings.text("build.tools.hand.player-changes-by-hand.unit.blocks");
        String brokePlural = brokeCount == 1
                ? Strings.text("build.tools.hand.player-changes-by-hand.unit.block")
                : Strings.text("build.tools.hand.player-changes-by-hand.unit.blocks");

        return MiniText.mm(Strings.text("build.tools.hand.player-changes-by-hand.summary.combined",
                "placedCount", placedCount, "placedPlural", placedPlural,
                "brokeCount", brokeCount, "brokePlural", brokePlural,
                "center", PointFmt.fmt10k(center)));
    }

    @EventHandler
    public void onPlace(CreativeBlockPlacedByHandEvent event) {
        BlockVec blockVec = event.getBlockPosition();
        before.set(blockVec, Block.AIR);
        after.set(blockVec, event.getBlock());
        bufferedCooldown.cooldown();
        placed.add(blockVec);
        //broke.remove(blockVec); looks better showing breaks AND places
    }

    @EventHandler
    public void onBreak(CreativeBlockBrokenByHandEvent event) {
        BlockVec blockVec = event.getBlockPosition();
        before.set(blockVec, event.getBlock());
        after.set(blockVec, Block.AIR);
        bufferedCooldown.cooldown();
        //placed.remove(blockVec);
        broke.add(blockVec);
    }

    @EventHandler
    public void onInvOpen(InventoryOpenEvent event) {
        flush();
    }

    @EventHandler
    public void onBlocksJob(BlocksJobQueuedEvent event) {
        flush();
    }
}