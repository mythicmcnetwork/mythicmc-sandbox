package com.mythicmc.sandboxmc.audit;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.build.mode.BuildMode;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.permission.AdminMode;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Player;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.player.PlayerBlockBreakEvent;
import net.minestom.server.event.player.PlayerBlockPlaceEvent;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.Material;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.UUID;

/**
 * Hand-placed/broken blocks anywhere in a sandbox, one row per burst (QUIET_MS of quiet or MAX_PER_ROW
 * blocks). Players who may use the build tools are skipped: BuildAudit already logs their hand edits.
 */
public final class BlockAudit {

    private static final Logger LOGGER = LoggerFactory.getLogger(BlockAudit.class);

    private static final long QUIET_MS = 4_000L;
    private static final int MAX_PER_ROW = 500;

    private static final AuditBatcher<UUID, Burst> BATCHER =
            new AuditBatcher<>("blocks", QUIET_MS, MAX_PER_ROW);

    private BlockAudit() {
    }

    /**
     * Call late in wiring, after the guards: a placement another listener cancelled is not an edit,
     * and this checks at fire time.
     */
    public static void register(GlobalEventHandler events) {
        events.addListener(PlayerBlockPlaceEvent.class, event -> {
            if (!event.isCancelled()) {
                onEdit(event.getPlayer(), event.getBlock(), event.getBlockPosition(), true);
            }
        });
        events.addListener(PlayerBlockBreakEvent.class, event -> {
            if (!event.isCancelled()) {
                onEdit(event.getPlayer(), event.getBlock(), event.getBlockPosition(), false);
            }
        });
        // A player who quits mid-burst still gets their row.
        events.addListener(PlayerDisconnectEvent.class,
                event -> BATCHER.flush(event.getPlayer().getUuid()));

        AuditBatcher.startSweeper(List.of(BATCHER));
        LOGGER.info("Block audit active (batched: flush after {}ms quiet or {} blocks).",
                QUIET_MS, MAX_PER_ROW);
    }

    private static void onEdit(Player player, Block block, Point at, boolean placed) {
        try {
            if (player == null || BuildMode.canEdit(player)) {
                return;
            }
            House house = SandboxServices.houses() == null ? null
                    : SandboxServices.houses().byInstance(player.getInstance());
            if (house == null) {
                return;
            }
            UUID id = player.getUuid();
            Burst burst = BATCHER.open(id, () -> new Burst(house, id));
            // Moving to another sandbox mid-burst: close the old row so new blocks are not filed
            // against the old plot.
            if (!burst.house.owner().equals(house.owner()) || burst.house.slot() != house.slot()) {
                BATCHER.flush(id);
                burst = BATCHER.open(id, () -> new Burst(house, id));
            }
            burst.add(block, at, placed);
            BATCHER.settle(id);
        } catch (Throwable t) {
            // An audit fault is a gap in a log, never a failed block placement.
            LOGGER.warn("Block audit capture failed (one edit unlogged): {}", t.toString());
        }
    }

    private static final class Burst implements AuditBatcher.Burst {
        private final House house;
        private final UUID actor;
        private int placed;
        private int broke;
        // Named and iconed after the last block placed, or the last broken when nothing was placed.
        private Material face;
        private String faceName;
        private Point first;
        private volatile long lastTouched;

        private Burst(House house, UUID actor) {
            this.house = house;
            this.actor = actor;
            this.lastTouched = System.currentTimeMillis();
        }

        @Override
        public int size() {
            return placed + broke;
        }

        @Override
        public long lastTouched() {
            return lastTouched;
        }

        @Override
        public void write() {
            Player player = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(actor);
            String actorName = player != null ? player.getUsername() : "Unknown";
            boolean staff = AdminMode.isActive(actor) && !actor.equals(house.owner());
            AuditLog.record(house.owner(), house.slot(), actor, actorName,
                    AuditAction.BLOCK_EDIT, subject(), summary(), first, face, staff);
        }

        private void add(Block block, Point at, boolean isPlace) {
            if (isPlace) {
                placed++;
            } else {
                broke++;
            }
            if (first == null && at != null) {
                first = new Vec(at.blockX(), at.blockY(), at.blockZ());
            }
            if (block != null && (isPlace || face == null)) {
                // Not every block has an item (wall torch, piston head); null falls back to the
                // action's icon.
                Material material = Material.fromKey(block.key());
                if (material != null) {
                    face = material;
                    faceName = prettyName(block);
                }
            }
            lastTouched = System.currentTimeMillis();
        }

        private String subject() {
            return faceName != null ? faceName : Strings.text("audit.block-audit.default-subject");
        }

        private String summary() {
            if (broke == 0) {
                return placed == 1
                        ? Strings.text("audit.block-audit.summary.placed.one", "count", placed)
                        : Strings.text("audit.block-audit.summary.placed.many", "count", placed);
            }
            if (placed == 0) {
                return broke == 1
                        ? Strings.text("audit.block-audit.summary.broke.one", "count", broke)
                        : Strings.text("audit.block-audit.summary.broke.many", "count", broke);
            }
            return Strings.text("audit.block-audit.summary.both", "placed", placed, "broke", broke);
        }

    }

    private static String prettyName(Block block) {
        String path = block.key().value();
        StringBuilder out = new StringBuilder(path.length());
        boolean upper = true;
        for (char c : path.toCharArray()) {
            if (c == '_') {
                out.append(' ');
                upper = true;
            } else {
                out.append(upper ? Character.toUpperCase(c) : c);
                upper = false;
            }
        }
        return out.toString();
    }
}
