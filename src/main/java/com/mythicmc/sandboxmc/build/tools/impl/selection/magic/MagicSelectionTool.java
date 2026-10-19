package com.mythicmc.sandboxmc.build.tools.impl.selection.magic;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolItemCommand;
import com.mythicmc.sandboxmc.build.history.builtin.SelectionChange;
import com.mythicmc.sandboxmc.build.mode.BuildMode;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.selection.CuboidSelection;
import com.mythicmc.sandboxmc.build.selection.TwoCuboidSelection;
import com.mythicmc.sandboxmc.build.support.CoolSound;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.click.ToolClick;
import com.mythicmc.sandboxmc.build.tools.click.ToolClickSide;
import com.mythicmc.sandboxmc.build.tools.click.impl.BlockToolClick;
import com.mythicmc.sandboxmc.build.tools.generics.NoDataTool;
import net.kyori.adventure.text.Component;
import net.minestom.server.command.builder.Command;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.sound.SoundEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Connected-structure irregular selection by rules (ConnectedSelectionScan); never changes world blocks. */
public final class MagicSelectionTool extends NoDataTool {
    private static final Logger LOG = LoggerFactory.getLogger(MagicSelectionTool.class);
    private final Map<UUID, UUID> pending = new ConcurrentHashMap<>();

    public MagicSelectionTool() {
        super(CreativeToolType.MAGIC_SELECTION);
    }

    @Override public boolean usesQSnipe(BuildPlayer player) { return true; }
    @Override public List<Command> createCommands() { return List.of(new ToolItemCommand<>(this) {}); }

    @Override public void writeUsage(List<Component> lore, Void settings, Void preferences) {
        lore.add(MiniText.mm("<green>'🖰 <#FF266E><b>SELECT OBJECT"));
        lore.addAll(MiniText.wrap("<gray>Select the connected structure. Ground is excluded automatically."));
        lore.add(Component.empty());
        lore.add(MiniText.mm("<green>🖰' <#FF266E><b>CLEAR SELECTION"));
        lore.addAll(MiniText.wrap("<gray>Clear the selected blocks."));
    }

    @Override protected void handleUse(BuildPlayer player, ToolClick click) {
        if (click.side() == ToolClickSide.RIGHT) {
            pending.remove(player.getUuid());
            ((com.mythicmc.sandboxmc.build.tools.impl.selection.regular.SelectionTool)
                    BuildMode.tools().get(CreativeToolType.SELECTION)).deselect(player);
            return;
        }
        if (!(click instanceof BlockToolClick target) || target.blockPosition() == null) return;
        Vec point = new Vec(target.blockPosition().blockX(), target.blockPosition().blockY(), target.blockPosition().blockZ());
        CreativeInstance instance = player.getInstance();
        if (instance.isOutOfBoundsBlock(point)) { player.sendOutOfBoundsMessage(); return; }
        if (instance.getChunkAt(point) == null || instance.getBlock(point).isAir()) return;
        UUID token = UUID.randomUUID();
        if (pending.putIfAbsent(player.getUuid(), token) != null) {
            player.sendMessage(MiniText.mm("<gray>Still finding the object… Right-click to cancel."));
            return;
        }
        java.util.concurrent.CompletableFuture.delayedExecutor(SCAN_SECONDS + 5, java.util.concurrent.TimeUnit.SECONDS)
                .execute(() -> pending.remove(player.getUuid(), token));
        player.sendMessage(MiniText.mm("<gray>Finding the object…"));
        new Scan(player, instance, point, token).capture();
    }

    /** The whole click, chunk loads and scan together. A failure must show up fast. */
    private static final int SCAN_SECONDS = 5;
    private static final String TIMED_OUT = "Magic Selection gave up after " + SCAN_SECONDS
            + " seconds; no partial selection was applied.";
    /** Main-thread time per tick. Higher finishes sooner but delays everyone else's tick. */
    private static final long TICK_BUDGET_NANOS = 8_000_000;
    /** Chunks loaded together around a missing one, instead of one chunk per tick. */
    private static final int PRELOAD_RADIUS = 2;

    private static final class NeedChunk extends RuntimeException {
        final int x,z;
        NeedChunk(int x,int z) { super(null,null,false,false); this.x=x; this.z=z; }
    }

    private final class Scan {
        final BuildPlayer player;
        final CreativeInstance instance;
        final Vec point;
        final UUID token;
        final CuboidSelection previous;
        final Object previousStorage;
        final String targetName;
        final ConnectedSelectionScan traversal;
        final it.unimi.dsi.fastutil.longs.LongOpenHashSet chunks = new it.unimi.dsi.fastutil.longs.LongOpenHashSet();
        final long expires = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(SCAN_SECONDS);
        final com.mythicmc.sandboxmc.bounds.WorldBounds bounds;
        final int minY, maxY;
        long lastChunkKey = Long.MIN_VALUE;
        long remainingMillis() { return Math.max(0, java.util.concurrent.TimeUnit.NANOSECONDS.toMillis(expires - System.nanoTime())); }
        net.minestom.server.instance.Chunk lastChunk;

        Scan(BuildPlayer player, CreativeInstance instance, Vec point, UUID token) {
            this.player=player; this.instance=instance; this.point=point; this.token=token;
            previous=player.getSelection(); previousStorage=previous.toStorage();
            targetName=instance.getBlock(point).name();
            bounds=com.mythicmc.sandboxmc.bounds.WorldBoundsService.boundsOf(instance);
            minY=instance.getCachedDimensionType().minY();
            maxY=instance.getCachedDimensionType().maxY();
            traversal=new ConnectedSelectionScan(this::block,point,minY);
        }
        net.minestom.server.instance.block.Block block(int x,int y,int z) {
            if(y<minY || y>=maxY || bounds!=null && !bounds.containsBlock(x,y,z))
                return net.minestom.server.instance.block.Block.AIR;
            long key=((long)(x>>4)<<32) | ((z>>4)&0xffffffffL);
            if(key!=lastChunkKey || lastChunk==null || !lastChunk.isLoaded()) {
                if(chunks.add(key) && chunks.size()>256)
                    throw new IllegalStateException("Search exceeds 256 chunks; no partial selection was applied.");
                lastChunk=instance.getChunk(x>>4,z>>4);
                lastChunkKey=key;
                if(lastChunk==null) throw new NeedChunk(x>>4,z>>4);
            }
            // Through the instance, which takes the chunk's read lock; reading the Chunk directly does not.
            return instance.getBlock(x,y,z,net.minestom.server.instance.block.Block.Getter.Condition.TYPE);
        }

        /** Why the scan can no longer apply, or null while it still can. "" stops without a message. */
        String stopReason() {
            if (!token.equals(pending.get(player.getUuid())) || !player.isOnline()) return "";
            if (player.getPlayer().getInstance() != instance) return "You left the world, so Magic Selection stopped.";
            if (!player.canEditWorld())
                return "You can no longer edit here, so Magic Selection stopped.";
            if (player.getSelection() != previous || !Objects.equals(previousStorage, previous.toStorage()))
                return "Your selection changed, so Magic Selection stopped.";
            return null;
        }

        boolean stopIfNeeded() {
            String reason = stopReason();
            if (reason == null) return false;
            if (reason.isEmpty()) pending.remove(player.getUuid(), token);
            else fail(reason);
            return true;
        }

        void capture() {
            if (stopIfNeeded()) return;
            if(System.nanoTime()>expires) { fail(TIMED_OUT); return; }
            try {
                traversal.advance(Integer.MAX_VALUE,System.nanoTime()+TICK_BUDGET_NANOS);
                if(!traversal.complete()) { player.scheduleNextTick(ignored -> capture()); return; }
                apply(traversal.result());
            } catch(NeedChunk missing) {
                loadAround(missing);
            } catch(Exception error) {
                LOG.warn("Magic Selection scan failed at {} {} {}: {}", point.blockX(), point.blockY(), point.blockZ(), error.getMessage());
                fail(error.getMessage());
            }
        }

        void loadAround(NeedChunk missing) {
            java.util.List<java.util.concurrent.CompletableFuture<?>> loads = new java.util.ArrayList<>();
            int seedX=point.blockX()>>4, seedZ=point.blockZ()>>4;
            int reach=(ConnectedSelectionScan.MAX_REACH>>4)+1;
            for(int cx=missing.x-PRELOAD_RADIUS;cx<=missing.x+PRELOAD_RADIUS;cx++)
                for(int cz=missing.z-PRELOAD_RADIUS;cz<=missing.z+PRELOAD_RADIUS;cz++) {
                    boolean needed=cx==missing.x && cz==missing.z;
                    if(!needed && (Math.abs(cx-seedX)>reach || Math.abs(cz-seedZ)>reach
                            || instance.getChunk(cx,cz)!=null)) continue;
                    loads.add(instance.loadChunk(cx,cz));
                }
            java.util.concurrent.CompletableFuture.allOf(loads.toArray(java.util.concurrent.CompletableFuture[]::new))
                    .orTimeout(remainingMillis(), java.util.concurrent.TimeUnit.MILLISECONDS)
                    .whenComplete((ignoredResult,error) -> {
                if(!player.isOnline()) { pending.remove(player.getUuid(),token); return; }
                player.scheduleNextTick(ignored -> {
                    if(stopIfNeeded()) return;
                    if(System.nanoTime()>expires) fail(TIMED_OUT);
                    else if(error!=null) fail("Could not load part of the structure; no partial selection was applied.");
                    else capture();
                });
            });
        }

        void apply(com.mythicmc.sandboxmc.build.selection.SelectionMask mask) {
            if (stopIfNeeded()) return;
            if (instance.getChunkAt(point) == null || !targetName.equals(instance.getBlock(point).name())) { fail("The target changed. Click again."); return; }
            var before = previous.toStorage();
            var next = TwoCuboidSelection.spawnMasked(player, mask);
            previous.remove();
            player.setSelection(next);
            pending.remove(player.getUuid(), token);
            Component message = MiniText.mm("<green>Selected " + mask.count() + " blocks in the object.");
            player.sendMessage(message);
            player.playSound(SoundEvent.BLOCK_NOTE_BLOCK_COW_BELL, 1.5, 1.0);
            player.addToHistory(toolType, "Magic Selection", message,
                    new CoolSound(SoundEvent.BLOCK_NOTE_BLOCK_COW_BELL, 1.5), new SelectionChange(before, player));
        }

        void fail(String message) {
            pending.remove(player.getUuid(), token);
            player.sendMessage(Component.text(message, net.kyori.adventure.text.format.NamedTextColor.RED));
        }
    }
}
