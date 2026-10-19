package com.mythicmc.sandboxmc.build.jobs;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import net.minestom.server.entity.Player;
import net.minestom.server.event.trait.PlayerInstanceEvent;
import net.minestom.server.instance.Instance;
import org.jetbrains.annotations.NotNull;

public class BlocksJobQueuedEvent implements PlayerInstanceEvent {
    private final BuildPlayer player;
    private final BlocksJob job;

    public BlocksJobQueuedEvent(BuildPlayer player, BlocksJob job) {
        this.player = player;
        this.job = job;
    }

    @Override
    public @NotNull Instance getInstance() {
        return player.getInstance();
    }

    @Override
    public @NotNull Player getPlayer() {
        return player.getPlayer();
    }

    public BlocksJob getJob() {
        return job;
    }
}
