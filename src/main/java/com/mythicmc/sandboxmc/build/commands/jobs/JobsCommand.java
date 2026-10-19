package com.mythicmc.sandboxmc.build.commands.jobs;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.jobs.BlocksJobQueue;
import com.mythicmc.sandboxmc.build.menu.CreativeMainMenu;
import com.mythicmc.sandboxmc.build.menu.jobs.JobsManagementMenu;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.CommandContext;
import org.jetbrains.annotations.NotNull;

public class JobsCommand extends Command {
    public static final String LABEL = "jobs";

    public JobsCommand() {
        super(LABEL);

        setDefaultExecutor(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                BlocksJobQueue jobQueue = player.getInstance().getJobQueue();
                CreativeMainMenu mainMenu = new CreativeMainMenu(player);
                new JobsManagementMenu(jobQueue, mainMenu).display(player.getPlayer());
            }
        });
    }
}
