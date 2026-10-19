package com.mythicmc.sandboxmc.build.ux;

import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.jobs.BlocksJob;
import com.mythicmc.sandboxmc.build.jobs.BlocksJobQueue;
import com.mythicmc.sandboxmc.build.jobs.BlocksWork;
import com.mythicmc.sandboxmc.build.support.ColorUtils;
import com.mythicmc.sandboxmc.build.support.GlobalMinestomTicker;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.build.support.RandUtil;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

// Per-job boss bar for builders, shown for queued jobs with an ETA of at least one second; destroyed when the job ends.
public class CreativeBossBarTask {
    private final CreativeInstance instance;
    private final BlocksJobQueue jobsQueue;

    private final Map<BlocksJob, BossBar> barPerJob = new HashMap<>();

    private final Map<BossBar, Set<Player>> viewersPerBar = new HashMap<>();

    public CreativeBossBarTask(CreativeInstance instance, BlocksJobQueue jobsQueue) {
        this.instance = instance;
        this.jobsQueue = jobsQueue;
    }

    public void tick() {
        if (GlobalMinestomTicker.getTick() % 3 != 0) return;

        cleanupDeadJobs();

        jobsQueue.getJobs().forEach(job -> {
            if (job.getETASeconds() < 1) return;
            barPerJob.computeIfAbsent(job, j -> {
                BossBar.Color color = pickColor();
                float percent = getJobPercent(job);
                Component name = getBarName(job, color);
                return BossBar.bossBar(name, percent, color, BossBar.Overlay.PROGRESS);
            });
        });

        // Not instance.showBossBar: it adds the bar to the instance's tracked set, which Entity.setInstance replays to new arrivals,
        // so a finished job's bar reappeared forever.
        Set<Player> audience = buildersInInstance();
        barPerJob.forEach((job, bar) -> {
            bar.name(getBarName(job, bar.color()));
            bar.progress(getJobPercent(job));
            updateViewers(bar, audience);
        });
    }

    private Set<Player> buildersInInstance() {
        return instance.getPlayers().stream()
                .filter(player -> Access.can(player, Capability.BUILD))
                .collect(Collectors.toSet());
    }

    private void updateViewers(BossBar bar, Set<Player> audience) {
        Set<Player> current = viewersPerBar.computeIfAbsent(bar, b -> new HashSet<>());

        Set<Player> added = new HashSet<>(audience);
        added.removeAll(current);
        if (!added.isEmpty()) {
            MinecraftServer.getBossBarManager().addBossBar(added, bar);
        }

        Set<Player> removed = new HashSet<>(current);
        removed.removeAll(audience);
        if (!removed.isEmpty()) {
            MinecraftServer.getBossBarManager().removeBossBar(removed, bar);
        }

        current.clear();
        current.addAll(audience);
    }

    private Component getBarName(BlocksJob job, BossBar.Color color) {
        TextColor nameColor = ColorUtils.BOSS_BAR_TO_TEXT_COLOR.get(color);
        String nameColorHex = nameColor.asHexString();

        String secondsFmt = NumberFmt.ONE_DECIMAL.format(job.getETASeconds()) + "s";

        float percent = getJobPercent(job);
        String percentFmt = NumberFmt.NO_DECIMAL.format(percent * 100) + "%";

        return MiniText.mm(Strings.text("build.ux.creative-boss-bar-task.bar-name",
                "ticket", job.getTicketNumber(), "color", nameColorHex, "job", job.getName(),
                "seconds", secondsFmt, "percent", percentFmt));
    }

    private float getJobPercent(BlocksJob job) {
        BlocksWork work = job.getWork();
        int placed = work.getPlacedSoFar();
        int total = work.getTotalToPlace();
        if (total <= 0) return 1.0f;
        return Math.min(1.0f, (float) placed / total);
    }

    private void cleanupDeadJobs() {
        // Keyed to queue membership, not job.isEnded(): a job can leave the queue (cancel, world switch) without the tick seeing isEnded.
        List<BlocksJob> active = jobsQueue.getJobs();
        barPerJob.entrySet().removeIf(entry -> {
            BlocksJob job = entry.getKey();
            BossBar bar = entry.getValue();

            boolean remove = job.isEnded() || !active.contains(job);
            if (remove) {
                // hideBossBar also drops it from the instance's tracked set; destroyBossBar alone left it replayed to new arrivals.
                instance.hideBossBar(bar);
                MinecraftServer.getBossBarManager().destroyBossBar(bar);
                viewersPerBar.remove(bar);
            }
            return remove;
        });
    }

    private static final Set<BossBar.Color> BB_COLORS = EnumSet.allOf(BossBar.Color.class);

    private BossBar.Color pickColor() {
        Set<BossBar.Color> existingColors = barPerJob.values().stream().map(BossBar::color).collect(Collectors.toSet());
        Set<BossBar.Color> missingColors = EnumSet.copyOf(BB_COLORS);
        missingColors.removeAll(existingColors);
        if (missingColors.isEmpty()) {
            missingColors = BB_COLORS;
        }
        return RandUtil.getRandom(new ArrayList<>(missingColors));
    }
}
