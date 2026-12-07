package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.perf.PerformanceMonitor;
import com.mythicmc.sandboxmc.perf.ThreadSampler;
import com.mythicmc.sandboxmc.rank.Staff;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.MinecraftServer;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.ArgumentWord;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Staff-only server health: {@code /perf [threads|worlds|entities|gc]}. The mod gate is the command condition. */
public final class PerformanceCommand extends SandboxCommands.PlayerCommand {

    private static final String GREEN = "#7bd88f";
    private static final String GOLD = "#fcca56";
    private static final String RED = "#F55C5C";
    private static final String GREY = "#9aa0a6";
    private static final String SKY = "#54b4f0";
    private static final String AMBER = "#f0a860";
    private static final String K = "command.performance-command.";
    private static final int TOP_ROWS = 8;

    public PerformanceCommand(Staff staff) {
        super(MenuGate.custom("staff.mod", Strings.text(K + "gate.refusal"), staff::isMod), K + "player-only",
                PerformanceCommand::summary, "performance", "perf", "tps");
        ArgumentWord view = ArgumentType.Word("view").from("summary", "threads", "worlds", "entities", "gc");
        view.setSuggestionCallback((sender, ctx, suggestion) -> {
            for (String option : new String[]{"threads", "worlds", "entities", "gc"}) {
                suggestion.addEntry(new SuggestionEntry(option));
            }
        });
        addSyntax((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text(K + "player-only"));
                return;
            }
            switch (ctx.get(view).toLowerCase()) {
                case "threads" -> threads(player);
                case "worlds" -> worlds(player);
                case "entities" -> entities(player);
                case "gc" -> gc(player);
                default -> summary(player);
            }
        }, view);
    }

    private static void summary(Player player) {
        PerformanceMonitor monitor = PerformanceMonitor.get();
        PerformanceMonitor.Stats stats = monitor == null ? null : monitor.snapshot();
        Msg.info(player, Strings.text(K + "summary.title"));
        if (stats == null) {
            Msg.line(player, Strings.text(K + "summary.warming-up", "grey", GREY));
        } else {
            Msg.line(player, Strings.text(K + "summary.tick",
                    "tpsCol", stats.tps() >= 19.5 ? GREEN : stats.tps() >= 17 ? GOLD : RED, "tps", fmt1(stats.tps()), "grey", GREY,
                    "avgCol", mspt(stats.avgMspt()), "avg", fmt1(stats.avgMspt()),
                    "p95Col", mspt(stats.p95Mspt()), "p95", fmt1(stats.p95Mspt()),
                    "maxCol", mspt(stats.maxMspt()), "max", fmt1(stats.maxMspt())));
            Msg.line(player, Strings.text(K + "summary.lock-wait", "grey", GREY, "col", mspt(stats.acquisitionMs()),
                    "ms", String.format("%.2f", stats.acquisitionMs()), "samples", stats.samples()));
        }
        Runtime rt = Runtime.getRuntime();
        long max = rt.maxMemory();
        long used = rt.totalMemory() - rt.freeMemory();
        long pct = max > 0 ? used * 100 / max : 0;
        Msg.line(player, Strings.text(K + "summary.memory", "col", band(pct, 60, 85), "used", mb(used), "max", mb(max), "pct", pct));
        Set<Instance> instances = MinecraftServer.getInstanceManager().getInstances();
        int chunks = instances.stream().mapToInt(i -> i.getChunks().size()).sum();
        int entities = instances.stream().mapToInt(i -> i.getEntities().size()).sum();
        Msg.line(player, Strings.text(K + "summary.totals",
                "sky", SKY, "players", MinecraftServer.getConnectionManager().getOnlinePlayerCount(), "gold", GOLD,
                "worlds", instances.size(), "amber", AMBER, "entities", entities, "green", GREEN, "chunks", chunks));
        Msg.line(player, Strings.text(K + "summary.drill-in"));
        Sounds.click(player);
    }

    private static void threads(Player player) {
        PerformanceMonitor monitor = PerformanceMonitor.get();
        Map<String, ThreadSampler.Sample> results = monitor == null ? Map.of() : monitor.threads();
        List<ThreadSampler.Sample> sorted = new ArrayList<>(results.values());
        sorted.sort(Comparator.comparingDouble(ThreadSampler.Sample::cpuPercent).reversed());
        top(player, Strings.text(K + "threads.title"), "threads.sampling", "threads.more", sorted,
                sample -> Strings.text(K + "threads.row", "col", band(sample.cpuPercent(), 20, 50),
                        "cpu", fmt1(sample.cpuPercent()), "name", shortName(sample.name()),
                        "waited", fmt1(sample.waitedPercent()), "blocked", fmt1(sample.blockedPercent())));
    }

    private static void worlds(Player player) {
        List<Instance> instances = new ArrayList<>(MinecraftServer.getInstanceManager().getInstances());
        instances.sort(Comparator.comparingInt((Instance i) -> i.getEntities().size())
                .thenComparingInt(i -> i.getChunks().size()).reversed());
        top(player, Strings.text(K + "worlds.title"), "worlds.none", "worlds.more", instances,
                inst -> Strings.text(K + "worlds.row", "gold", GOLD, "label", worldLabel(inst),
                        "amber", AMBER, "entities", inst.getEntities().size(), "green", GREEN,
                        "chunks", inst.getChunks().size(), "sky", SKY, "players", inst.getPlayers().size()));
    }

    private static void entities(Player player) {
        Map<String, Long> counts = MinecraftServer.getInstanceManager().getInstances().stream()
                .flatMap(inst -> inst.getEntities().stream())
                .collect(Collectors.groupingBy(entity -> entity.getEntityType().name(), LinkedHashMap::new, Collectors.counting()));
        List<Map.Entry<String, Long>> sorted = new ArrayList<>(counts.entrySet());
        sorted.sort(Map.Entry.<String, Long>comparingByValue().reversed());
        long total = counts.values().stream().mapToLong(Long::longValue).sum();
        top(player, Strings.text(K + "entities.title", "total", total), "entities.none", "entities.more", sorted,
                entry -> Strings.text(K + "entities.row", "amber", AMBER, "count", entry.getValue(),
                        "type", afterColon(entry.getKey())));
    }

    /** A titled listing of the first {@link #TOP_ROWS} rows, with a "+N more" footer or an empty line. */
    private static <T> void top(Player player, String title, String emptyKey, String moreKey, List<T> sorted,
                                Function<T, String> row) {
        Msg.info(player, title);
        if (sorted.isEmpty()) {
            Msg.line(player, Strings.text(K + emptyKey));
        }
        sorted.stream().limit(TOP_ROWS).forEach(item -> Msg.line(player, row.apply(item)));
        if (sorted.size() > TOP_ROWS) {
            Msg.line(player, Strings.text(K + moreKey, "count", sorted.size() - TOP_ROWS, "top", TOP_ROWS));
        }
        Sounds.click(player);
    }

    private static void gc(Player player) {
        Runtime rt = Runtime.getRuntime();
        long before = rt.totalMemory() - rt.freeMemory();
        System.gc();
        long after = rt.totalMemory() - rt.freeMemory();
        Msg.info(player, Strings.text(K + "gc.title"));
        Msg.line(player, Strings.text(K + "gc.result",
                "green", GREEN, "freed", mb(Math.max(0, before - after)), "before", mb(before), "after", mb(after)));
        Sounds.success(player);
    }

    private static String worldLabel(Instance inst) {
        Set<Player> players = inst.getPlayers();
        if (!players.isEmpty()) {
            String first = players.iterator().next().getUsername();
            return players.size() == 1 ? first : first + " +" + (players.size() - 1);
        }
        return afterColon(inst.getDimensionName()) + " " + inst.getUuid().toString().substring(0, 8);
    }

    private static long mb(long bytes) {
        return bytes / (1024 * 1024);
    }

    private static String fmt1(double value) {
        return String.format("%.1f", value);
    }

    private static String shortName(String threadName) {
        return threadName.length() > 34 ? threadName.substring(0, 33) + "…" : threadName;
    }

    private static String afterColon(String key) {
        return key.substring(key.indexOf(':') + 1);
    }

    /** Milliseconds against the 50 ms tick budget: headroom, warm, over. */
    private static String mspt(double ms) {
        return band(ms, 25, 45);
    }

    /** Green below {@code warm}, gold below {@code hot}, red from there. */
    private static String band(double value, double warm, double hot) {
        return value < warm ? GREEN : value < hot ? GOLD : RED;
    }
}
