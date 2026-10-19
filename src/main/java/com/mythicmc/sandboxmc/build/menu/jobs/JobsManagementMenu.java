package com.mythicmc.sandboxmc.build.menu.jobs;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.autoupdate.AutoUpdateMenu;
import com.mythicmc.sandboxmc.core.gui.builtin.StaticButton;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.commands.jobs.JobsCommand;
import com.mythicmc.sandboxmc.build.jobs.BlocksJob;
import com.mythicmc.sandboxmc.build.jobs.BlocksJobQueue;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.*;


public class JobsManagementMenu extends ChestMenu implements AutoUpdateMenu {
    public static final String ICON = "\uD83C\uDFD7"; // 🏗️

    private final BlocksJobQueue jobsQueue;
    private final ChestMenu parent;

    private final Set<BlocksJob> knownJobs = new HashSet<>();

    public JobsManagementMenu(BlocksJobQueue jobsQueue, ChestMenu parent) {
        super(Strings.text("build.menu.jobs.jobs-management-menu.title", "icon", ICON));
        this.jobsQueue = jobsQueue;
        this.parent = parent;
    }

    @Override
    protected void registerButtons() {
        knownJobs.addAll(jobsQueue.getJobs());
        List<BlocksJob> jobs = knownJobs.stream()
                .sorted(Comparator.comparingInt(BlocksJob::getTicketNumber))
                .toList();
        if (jobs.isEmpty()) {
            reg(22, new StaticButton(MenuStack.of(Material.BLACK_STAINED_GLASS)
                    .name(MiniText.mm(Strings.text("build.menu.jobs.jobs-management-menu.no-jobs-title")))
                    .lore(MiniText.wrap(Strings.text("build.menu.jobs.jobs-management-menu.no-jobs.lore")))));
        } else {
            ChestLayouts.INSIDE.distribute(jobs, (slot, job) -> {
                reg(slot, new JobButton(job, slot));
            });
        }

        reg().goBack(parent);
        reg(size.bottomCenter() + 1, CancelLatestJobButton::new);
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.menu.jobs.jobs-management-menu.button.title", "icon", ICON));

        List<Component> lore = new ArrayList<>();
        lore.add(MiniText.mm("<cmd>" + String.valueOf(JobsCommand.LABEL)));
        lore.add(Component.empty());

        lore.addAll(MiniText.wrap(Strings.text("build.menu.jobs.jobs-management-menu.lore.description")));

        lore.add(Component.empty());
        lore.add(MiniText.mm(Strings.text("build.menu.jobs.jobs-management-menu.lore.cta")));

        return MenuStack.of(Material.IRON_PICKAXE).name(name).lore(lore).build();
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
