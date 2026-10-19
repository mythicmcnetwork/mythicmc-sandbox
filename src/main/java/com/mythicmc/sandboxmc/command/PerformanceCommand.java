package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.perf.PerformanceMonitor;
import com.mythicmc.sandboxmc.perf.ThreadSampler;
import com.mythicmc.sandboxmc.rank.Staff;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.MinecraftServer;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.ArgumentWord;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class PerformanceCommand extends Command implements Gated {

    // Thresholds against the 50 ms tick budget: headroom, warm, over.
    private static final String GREEN = "#7bd88f";
    private static final String GOLD = "#fcca56";
    private static final String RED = "#F55C5C";
    private static final String GREY = "#9aa0a6";
    private static final String SKY = "#54b4f0";
    private static final String AMBER = "#f0a860";

    private static final int TOP_ROWS = 8;

    private final Staff staff;

    public PerformanceCommand(Staff staff) {
        super("performance", "perf", "tps");
        this.staff = staff;

        ArgumentWord view = ArgumentType.Word("view").from("summary", "threads", "worlds", "entities", "gc");
        view.setSuggestionCallback((sender, ctx, suggestion) -> {
            for (String option : new String[]{"threads", "worlds", "entities", "gc"}) {
                suggestion.addEntry(new SuggestionEntry(option));
            }
        });

        setDefaultExecutor((sender, ctx) -> {
            if (gate(sender) instanceof Player player) {
                summary(player);
            }
        });

        addSyntax((sender, ctx) -> {
            if (!(gate(sender) instanceof Player player)) {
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

    private Player gate(net.minestom.server.command.CommandSender sender) {
        if (!(sender instanceof Player player)) {
            Msg.cant(sender, Strings.text("command.performance-command.player-only"));
            return null;
        }
        if (!staff.isMod(player)) {
            Msg.cant(player, Strings.text("command.performance-command.no-permission"));
            Sounds.fail(player);
            return null;
        }
        return player;
    }

    private void summary(Player player) {
        PerformanceMonitor monitor = PerformanceMonitor.get();
        PerformanceMonitor.Stats stats = monitor == null ? null : monitor.snapshot();

        Msg.info(player, Strings.text("command.performance-command.summary.title"));

        if (stats == null) {
            Msg.line(player, Strings.text("command.performance-command.summary.warming-up", "grey", GREY));
        } else {
            String tpsCol = tpsColor(stats.tps());
            Msg.line(player, Strings.text("command.performance-command.summary.tick",
                    "tpsCol", tpsCol, "tps", String.format("%.1f", stats.tps()),
                    "grey", GREY,
                    "avgCol", msptColor(stats.avgMspt()), "avg", String.format("%.1f", stats.avgMspt()),
                    "p95Col", msptColor(stats.p95Mspt()), "p95", String.format("%.1f", stats.p95Mspt()),
                    "maxCol", msptColor(stats.maxMspt()), "max", String.format("%.1f", stats.maxMspt())));
            Msg.line(player, Strings.text("command.performance-command.summary.lock-wait",
                    "grey", GREY, "col", msptColor(stats.acquisitionMs()),
                    "ms", String.format("%.2f", stats.acquisitionMs()), "samples", stats.samples()));
        }

        Runtime rt = Runtime.getRuntime();
        long max = rt.maxMemory();
        long used = rt.totalMemory() - rt.freeMemory();
        long pct = max > 0 ? used * 100 / max : 0;
        Msg.line(player, Strings.text("command.performance-command.summary.memory",
                "col", memColor(pct), "used", mb(used), "max", mb(max), "pct", pct));

        Set<Instance> instances = MinecraftServer.getInstanceManager().getInstances();
        int chunks = 0;
        int ents = 0;
        for (Instance inst : instances) {
            chunks += inst.getChunks().size();
            ents += inst.getEntities().size();
        }
        int players = MinecraftServer.getConnectionManager().getOnlinePlayerCount();
        Msg.line(player, Strings.text("command.performance-command.summary.totals",
                "sky", SKY, "players", players, "gold", GOLD, "worlds", instances.size(),
                "amber", AMBER, "entities", ents, "green", GREEN, "chunks", chunks));

        Msg.line(player, Strings.text("command.performance-command.summary.drill-in"));
        Sounds.click(player);
    }

    private void threads(Player player) {
        PerformanceMonitor monitor = PerformanceMonitor.get();
        Map<String, ThreadSampler.Sample> results = monitor == null ? Map.of() : monitor.threads();
        Msg.info(player, Strings.text("command.performance-command.threads.title"));
        if (results.isEmpty()) {
            Msg.line(player, Strings.text("command.performance-command.threads.sampling"));
            Sounds.click(player);
            return;
        }
        List<ThreadSampler.Sample> sorted = new ArrayList<>(results.values());
        sorted.sort(Comparator.comparingDouble(ThreadSampler.Sample::cpuPercent).reversed());
        int shown = 0;
        for (ThreadSampler.Sample sample : sorted) {
            if (shown++ >= TOP_ROWS) {
                break;
            }
            String col = cpuColor(sample.cpuPercent());
            Msg.line(player, Strings.text("command.performance-command.threads.row",
                    "col", col, "cpu", String.format("%.1f", sample.cpuPercent()),
                    "name", shortName(sample.name()),
                    "waited", String.format("%.1f", sample.waitedPercent()),
                    "blocked", String.format("%.1f", sample.blockedPercent())));
        }
        if (sorted.size() > TOP_ROWS) {
            Msg.line(player, Strings.text("command.performance-command.threads.more",
                    "count", sorted.size() - TOP_ROWS, "top", TOP_ROWS));
        }
        Sounds.click(player);
    }

    private void worlds(Player player) {
        List<Instance> instances = new ArrayList<>(MinecraftServer.getInstanceManager().getInstances());
        instances.sort(Comparator.comparingInt((Instance i) -> i.getEntities().size())
                .thenComparingInt(i -> i.getChunks().size()).reversed());
        Msg.info(player, Strings.text("command.performance-command.worlds.title"));
        if (instances.isEmpty()) {
            Msg.line(player, Strings.text("command.performance-command.worlds.none"));
            Sounds.click(player);
            return;
        }
        int shown = 0;
        for (Instance inst : instances) {
            if (shown++ >= TOP_ROWS) {
                break;
            }
            int ents = inst.getEntities().size();
            int chunks = inst.getChunks().size();
            Set<Player> ps = inst.getPlayers();
            Msg.line(player, Strings.text("command.performance-command.worlds.row",
                    "gold", GOLD, "label", worldLabel(inst), "amber", AMBER, "entities", ents,
                    "green", GREEN, "chunks", chunks, "sky", SKY, "players", ps.size()));
        }
        if (instances.size() > TOP_ROWS) {
            Msg.line(player, Strings.text("command.performance-command.worlds.more",
                    "count", instances.size() - TOP_ROWS));
        }
        Sounds.click(player);
    }

    private void entities(Player player) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        int total = 0;
        for (Instance inst : MinecraftServer.getInstanceManager().getInstances()) {
            for (Entity entity : inst.getEntities()) {
                String type = entity.getEntityType().name();
                counts.merge(type, 1, Integer::sum);
                total++;
            }
        }
        Msg.info(player, Strings.text("command.performance-command.entities.title", "total", total));
        if (counts.isEmpty()) {
            Msg.line(player, Strings.text("command.performance-command.entities.none"));
            Sounds.click(player);
            return;
        }
        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(counts.entrySet());
        sorted.sort(Comparator.comparingInt((Map.Entry<String, Integer> e) -> e.getValue()).reversed());
        int shown = 0;
        for (Map.Entry<String, Integer> entry : sorted) {
            if (shown++ >= TOP_ROWS) {
                break;
            }
            Msg.line(player, Strings.text("command.performance-command.entities.row",
                    "amber", AMBER, "count", entry.getValue(), "type", cleanType(entry.getKey())));
        }
        if (sorted.size() > TOP_ROWS) {
            Msg.line(player, Strings.text("command.performance-command.entities.more",
                    "count", sorted.size() - TOP_ROWS));
        }
        Sounds.click(player);
    }

    private void gc(Player player) {
        Runtime rt = Runtime.getRuntime();
        long before = rt.totalMemory() - rt.freeMemory();
        System.gc();
        long after = rt.totalMemory() - rt.freeMemory();
        long freed = Math.max(0, before - after);
        Msg.info(player, Strings.text("command.performance-command.gc.title"));
        Msg.line(player, Strings.text("command.performance-command.gc.result",
                "green", GREEN, "freed", mb(freed), "before", mb(before), "after", mb(after)));
        Sounds.success(player);
    }

    private static String worldLabel(Instance inst) {
        Set<Player> ps = inst.getPlayers();
        if (!ps.isEmpty()) {
            Player first = ps.iterator().next();
            return ps.size() == 1 ? first.getUsername() : first.getUsername() + " +" + (ps.size() - 1);
        }
        String dim = inst.getDimensionName();
        int slash = dim.indexOf(':');
        String shortDim = slash >= 0 ? dim.substring(slash + 1) : dim;
        return shortDim + " " + inst.getUuid().toString().substring(0, 8);
    }

    private static long mb(long bytes) {
        return bytes / (1024 * 1024);
    }

    private static String shortName(String threadName) {
        return threadName.length() > 34 ? threadName.substring(0, 33) + "…" : threadName;
    }

    private static String cleanType(String entityKey) {
        int slash = entityKey.indexOf(':');
        return slash >= 0 ? entityKey.substring(slash + 1) : entityKey;
    }

    private static String tpsColor(double tps) {
        if (tps >= 19.5) {
            return GREEN;
        }
        return tps >= 17 ? GOLD : RED;
    }

    private static String msptColor(double mspt) {
        if (mspt < 25) {
            return GREEN;
        }
        return mspt < 45 ? GOLD : RED;
    }

    private static String memColor(long pct) {
        if (pct < 60) {
            return GREEN;
        }
        return pct < 85 ? GOLD : RED;
    }

    private static String cpuColor(double cpu) {
        if (cpu < 20) {
            return GREEN;
        }
        return cpu < 50 ? GOLD : RED;
    }

    @Override
    public MenuGate gate() {
        return MenuGate.custom("staff.mod",
                Strings.text("command.performance-command.gate.refusal"), staff::isMod);
    }
}
