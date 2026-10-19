package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.hologram.HologramEntity;
import com.mythicmc.sandboxmc.npc.Npc;
import com.mythicmc.sandboxmc.perf.EntityLimits;
import com.mythicmc.sandboxmc.perf.PerformanceMonitor;
import com.mythicmc.sandboxmc.rank.Staff;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.util.SandboxPaths;
import net.minestom.server.MinecraftServer;
import net.minestom.server.command.CommandSender;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.metadata.display.BlockDisplayMeta;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.tag.Tag;
import net.minestom.server.timer.TaskSchedule;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

/**
 * Dev bench: pushes the current plot to an extreme and reports the cost. {@code npcs} deliberately ignores {@link
 * EntityLimits}.
 */
public final class TestCommand extends Command implements Gated {

    private static final Tag<Boolean> STRESS = Tag.Boolean("sandbox:stress_test");

    private static final int DISPLAYS = 15_000;
    private static final int OTHER_ENTITIES = 300;
    private static final int NPCS = 300;
    private static final int HOLOGRAMS = 300;

    /**
     * Cap for {@code /test npcs}: 50,000 spawned 100k entities and left joining clients stuck on "Loading terrain...".
     */
    private static final int MAX_CROWD = 50_000;

    /**
     * Gap between placed states on every axis, so neighbours cannot change a state's shape (fences, walls, redstone).
     */
    private static final int FILL_SPACING = 2;

    private static final int FILL_BASE_Y = House.SPAWN.blockY() + 1;

    private static final int MAX_Y = 319;

    private final HouseManager houses;
    private final Staff staff;

    // Keyed by UUID so an unloaded plot's entry cannot keep its instance alive.
    private final Map<UUID, Fill> fills = new ConcurrentHashMap<>();

    private record Fill(int placed, int cells, int baseY) {}

    public TestCommand(HouseManager houses, Staff staff) {
        super("test");
        this.houses = houses;
        this.staff = staff;

        var countArg = ArgumentType.Integer("count").between(1, MAX_CROWD);

        setDefaultExecutor((sender, ctx) -> usage(sender));
        addSyntax((sender, ctx) -> {
            Player player = asPlayer(sender);
            if (player != null) {
                stress(player);
            }
        }, ArgumentType.Literal("stress"));
        addSyntax((sender, ctx) -> {
            Player player = asPlayer(sender);
            if (player != null) {
                crowd(player, NPCS);
            }
        }, ArgumentType.Literal("npcs"));
        addSyntax((sender, ctx) -> {
            Player player = asPlayer(sender);
            if (player != null) {
                crowd(player, ctx.get(countArg));
            }
        }, ArgumentType.Literal("npcs"), countArg);
        addSyntax((sender, ctx) -> {
            Player player = asPlayer(sender);
            if (player != null) {
                fullPlot(player);
            }
        }, ArgumentType.Literal("fullplot"));
        addSyntax((sender, ctx) -> {
            Player player = asPlayer(sender);
            if (player != null) {
                clear(player);
            }
        }, ArgumentType.Literal("clear"));
    }

    private static void usage(CommandSender sender) {
        Msg.usage(sender, Strings.text("command.test-command.usage"));
        Msg.line(sender, Strings.text("command.test-command.usage.stress"));
        Msg.line(sender, Strings.text("command.test-command.usage.npcs", "max", fmt(MAX_CROWD)));
        Msg.line(sender, Strings.text("command.test-command.usage.fullplot"));
        Msg.line(sender, Strings.text("command.test-command.usage.clear"));
    }

    private static Player asPlayer(CommandSender sender) {
        if (sender instanceof Player player) {
            return player;
        }
        Msg.cant(sender, Strings.text("command.test-command.player-only"));
        return null;
    }

    private House standingIn(Player player) {
        Instance instance = player.getInstance();
        House house = instance == null ? null : houses.byInstance(instance);
        if (house == null) {
            Msg.cant(player, Strings.text("command.test-command.stand-in-sandbox"));
        }
        return house;
    }

    private void stress(Player player) {
        House house = standingIn(player);
        if (house == null) {
            return;
        }
        Instance instance = house.instance();
        Pos origin = player.getPosition();

        Msg.warn(player, Strings.text("command.test-command.stress.warn"));

        Runtime runtime = Runtime.getRuntime();
        long heapBefore = runtime.totalMemory() - runtime.freeMemory();

        long displayMs = time(() -> spawnDisplays(instance, origin, DISPLAYS));
        long npcMs = time(() -> spawnNpcs(instance, origin, NPCS));
        long holoMs = time(() -> spawnHolograms(instance, origin, HOLOGRAMS));
        long otherMs = time(() -> spawnOther(instance, origin, OTHER_ENTITIES));

        long heapAfter = runtime.totalMemory() - runtime.freeMemory();

        settleThenSave(player, house, (stats, saveMs) -> {
            int live = house.instance().getEntities().size();
            long sidecar = sidecarBytes(house);

            Msg.blank(player);
            Msg.line(player, Strings.text("command.test-command.stress.report.title"));
            Msg.line(player, Strings.text("command.test-command.report.entities-in-plot", "live", fmt(live)));
            Msg.line(player, Strings.text("command.test-command.stress.report.displays",
                    "count", fmt(DISPLAYS), "ms", displayMs));
            Msg.line(player, Strings.text("command.test-command.stress.report.npcs",
                    "count", fmt(NPCS), "ms", npcMs));
            Msg.line(player, Strings.text("command.test-command.stress.report.holograms",
                    "count", fmt(HOLOGRAMS), "ms", holoMs));
            Msg.line(player, Strings.text("command.test-command.stress.report.other-entities",
                    "count", fmt(OTHER_ENTITIES), "ms", otherMs));
            Msg.line(player, Strings.text("command.test-command.report.heap",
                    "added", mb(heapAfter - heapBefore), "live", mb(heapAfter)));
            tickLines(player, stats);
            Msg.line(player, Strings.text("command.test-command.stress.report.save",
                    "ms", saveMs, "kb", kb(sidecar)));
            footer(player);
        });
    }

    private void crowd(Player player, int count) {
        House house = standingIn(player);
        if (house == null) {
            return;
        }
        Instance instance = house.instance();
        Pos origin = player.getPosition();

        Msg.warn(player, Strings.text("command.test-command.crowd.warn", "count", fmt(count)));

        Runtime runtime = Runtime.getRuntime();
        long heapBefore = runtime.totalMemory() - runtime.freeMemory();

        long npcMs = time(() -> spawnNpcs(instance, origin, count));
        long holoMs = time(() -> spawnHolograms(instance, origin, count));

        long heapAfter = runtime.totalMemory() - runtime.freeMemory();

        settleThenSave(player, house, (stats, saveMs) -> {
            int live = house.instance().getEntities().size();

            Msg.blank(player);
            Msg.line(player, Strings.text("command.test-command.crowd.report.title"));
            Msg.line(player, Strings.text("command.test-command.report.entities-in-plot", "live", fmt(live)));
            Msg.line(player, Strings.text("command.test-command.crowd.report.npcs",
                    "count", fmt(count), "ms", npcMs));
            Msg.line(player, Strings.text("command.test-command.crowd.report.holograms",
                    "count", fmt(count), "ms", holoMs));
            Msg.line(player, Strings.text("command.test-command.report.heap",
                    "added", mb(heapAfter - heapBefore), "live", mb(heapAfter)));
            tickLines(player, stats);
            Msg.line(player, Strings.text("command.test-command.crowd.report.save", "ms", saveMs));
            footer(player);
        });
    }

    // Chunk loads run off the tick; the fill runs on the instance scheduler once they are ready, as House.fillNewGrass
    // does.
    private void fullPlot(Player player) {
        House house = standingIn(player);
        if (house == null) {
            return;
        }
        Instance instance = house.instance();

        List<Block> states = allStates();
        int cells = Math.max(1, (house.plotSize() - 2) / FILL_SPACING);
        int perLayer = cells * cells;
        int layers = (states.size() + perLayer - 1) / perLayer;
        int topY = FILL_BASE_Y + (layers - 1) * FILL_SPACING;
        if (topY > MAX_Y) {
            // A grid that ran out of world would silently place a fraction of the states and read as a pass.
            Msg.cant(player, Strings.text("command.test-command.fullplot.too-small", "layers", fmt(layers)));
            return;
        }

        Msg.warn(player, Strings.text("command.test-command.fullplot.warn",
                "states", fmt(states.size()), "layers", fmt(layers)));

        int span = (cells - 1) * FILL_SPACING + 1;
        int maxChunk = span >> 4;
        List<java.util.concurrent.CompletableFuture<?>> loads = new ArrayList<>();
        for (int cx = 0; cx <= maxChunk; cx++) {
            for (int cz = 0; cz <= maxChunk; cz++) {
                loads.add(instance.loadChunk(cx, cz));
            }
        }
        java.util.concurrent.CompletableFuture
                .allOf(loads.toArray(java.util.concurrent.CompletableFuture[]::new))
                .thenRun(() -> instance.scheduler().scheduleNextTick(() -> {
                    long fillMs = time(() -> place(instance, states, cells));
                    fills.put(instance.getUuid(), new Fill(states.size(), cells, FILL_BASE_Y));
                    fullPlotReport(player, house, states, cells, layers, fillMs);
                }));
    }

    private void fullPlotReport(Player player, House house, List<Block> states, int cells, int layers,
                                long fillMs) {
        int blocks = Block.staticRegistry().values().size();
        settleThenSave(player, house, (stats, saveMs) -> {
            Msg.blank(player);
            Msg.line(player, Strings.text("command.test-command.fullplot.report.title"));
            Msg.line(player, Strings.text("command.test-command.fullplot.report.block-types", "blocks", fmt(blocks)));
            Msg.line(player, Strings.text("command.test-command.fullplot.report.states-placed",
                    "count", fmt(states.size()), "ms", fillMs));
            Msg.line(player, Strings.text("command.test-command.fullplot.report.grid",
                    "cells", fmt(cells), "layers", fmt(layers), "spacing", FILL_SPACING, "baseY", FILL_BASE_Y));
            tickLines(player, stats);
            Msg.line(player, Strings.text("command.test-command.fullplot.report.save", "ms", saveMs));
            Msg.blank(player);
            Msg.line(player, Strings.text("command.test-command.fullplot.report.note1"));
            Msg.line(player, Strings.text("command.test-command.fullplot.report.note2"));
            footer(player);
        });
    }

    private static List<Block> allStates() {
        List<Block> states = new ArrayList<>(Block.statesCount());
        for (Block block : Block.staticRegistry().values()) {
            states.addAll(block.possibleStates());
        }
        return states;
    }

    /** Same walk for placing and clearing, so clear is the exact inverse of the fill. */
    private static void place(Instance instance, List<Block> states, int cells) {
        for (int i = 0; i < states.size(); i++) {
            setCell(instance, i, cells, states.get(i));
        }
    }

    private static void setCell(Instance instance, int i, int cells, Block block) {
        int perLayer = cells * cells;
        int cell = i % perLayer;
        int layer = i / perLayer;
        int x = 1 + (cell % cells) * FILL_SPACING;
        int z = 1 + (cell / cells) * FILL_SPACING;
        int y = FILL_BASE_Y + layer * FILL_SPACING;
        instance.setBlock(x, y, z, block);
    }

    private void clear(Player player) {
        Instance instance = player.getInstance();
        if (instance == null) {
            return;
        }
        List<Entity> mine = instance.getEntities().stream()
                .filter(TestCommand::isStressEntity)
                .toList();
        mine.forEach(Entity::remove);

        Fill fill = fills.remove(instance.getUuid());
        if (fill != null) {
            for (int i = 0; i < fill.placed(); i++) {
                setCell(instance, i, fill.cells(), Block.AIR);
            }
        }
        int blocks = fill == null ? 0 : fill.placed();
        Msg.success(player, Strings.text("command.test-command.clear.report",
                "removed", fmt(mine.size()), "blocks", fmt(blocks)));
    }

    private static boolean isStressEntity(Entity entity) {
        return Boolean.TRUE.equals(entity.getTag(STRESS));
    }

    private void spawnDisplays(Instance instance, Pos origin, int count) {
        for (int i = 0; i < count; i++) {
            Entity entity = new Entity(EntityType.BLOCK_DISPLAY);
            entity.setNoGravity(true);
            if (entity.getEntityMeta() instanceof BlockDisplayMeta meta) {
                meta.setBlockState(Block.STONE);
                meta.setBrightness(15, 15);
            }
            entity.setTag(STRESS, true);
            entity.setInstance(instance, scatter(origin, i));
        }
    }

    private void spawnNpcs(Instance instance, Pos origin, int count) {
        for (int i = 0; i < count; i++) {
            Npc npc = new Npc(EntityType.VILLAGER);
            npc.setTag(STRESS, true);
            npc.setInstance(instance, scatter(origin, i));
        }
    }

    private void spawnHolograms(Instance instance, Pos origin, int count) {
        for (int i = 0; i < count; i++) {
            HologramEntity holo = new HologramEntity();
            holo.hologram().setLines(Strings.lines("command.test-command.stress-hologram.lines"));
            holo.setTag(STRESS, true);
            holo.setInstance(instance, scatter(origin, i)).thenRun(holo::placeHologram);
        }
    }

    private void spawnOther(Instance instance, Pos origin, int count) {
        for (int i = 0; i < count; i++) {
            Entity entity = new Entity(EntityType.ARMOR_STAND);
            entity.setNoGravity(true);
            entity.setTag(STRESS, true);
            entity.setInstance(instance, scatter(origin, i));
        }
    }

    private static Pos scatter(Pos origin, int i) {
        int side = 64;
        return origin.add((i % side) - side / 2.0, (i / (side * side)) % 32, ((i / side) % side) - side / 2.0);
    }

    // Settles 5 s first; the save runs on a pool thread because joining its future on the tick would park the server.
    private void settleThenSave(Player player, House house, BiConsumer<PerformanceMonitor.Stats, Long> report) {
        Msg.line(player, Strings.text("command.test-command.settle.reading"));
        MinecraftServer.getSchedulerManager().buildTask(() -> {
            PerformanceMonitor.Stats stats = PerformanceMonitor.get().snapshot();
            java.util.concurrent.CompletableFuture
                    .runAsync(() -> {
                        long saveStart = System.nanoTime();
                        house.autosave().join();
                        report.accept(stats, (System.nanoTime() - saveStart) / 1_000_000);
                    })
                    .exceptionally(error -> {
                        Msg.error(player, Strings.text("command.test-command.settle.save-failed",
                                "error", error.getMessage()));
                        return null;
                    });
        }).delay(TaskSchedule.seconds(5)).schedule();
    }

    private static void tickLines(Player player, PerformanceMonitor.Stats stats) {
        Msg.line(player, Strings.text("command.test-command.report.tick",
                "avg", round(stats.avgMspt()), "p95", round(stats.p95Mspt()), "max", round(stats.maxMspt())));
        Msg.line(player, Strings.text("command.test-command.report.tps", "tps", round(stats.tps())));
    }

    private static void footer(Player player) {
        Msg.blank(player);
        Msg.line(player, Strings.text("command.test-command.footer.tick-note"));
        Msg.line(player, Strings.text("command.test-command.footer.run-clear"));
    }

    private static long time(Runnable work) {
        long start = System.nanoTime();
        work.run();
        return (System.nanoTime() - start) / 1_000_000;
    }

    private static long sidecarBytes(House house) {
        try {
            java.nio.file.Path file = SandboxPaths.worlds("houses",
                    house.owner().toString(), String.valueOf(house.slot()), "entities.json");
            return java.nio.file.Files.exists(file) ? java.nio.file.Files.size(file) : 0;
        } catch (Exception unreadable) {
            return 0;
        }
    }

    private static String fmt(int n) {
        return String.format("%,d", n);
    }

    private static long mb(long bytes) {
        return bytes / (1024 * 1024);
    }

    private static long kb(long bytes) {
        return bytes / 1024;
    }

    private static String round(double value) {
        return String.format("%.1f", value);
    }

    @Override
    public MenuGate gate() {
        // Gate on admin RANK, not AdminMode: a Minestom condition also controls visibility, so the command vanished
        // from tab completion until /admin was typed.
        return MenuGate.custom("staff.admin", staff::isAdmin);
    }
}
