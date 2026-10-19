package com.mythicmc.sandboxmc.sound;

import net.kyori.adventure.sound.Sound;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.timer.TaskSchedule;

/**
 * Plays a {@link Tune} over time: the first note plays immediately, later ones are scheduled one-shot at the running
 * sum of delays (a step's delay is the gap before the NEXT note). Notes for a player who has left are dropped. Shared
 * by {@code PlayTuneAction} and the studio previews.
 */
public final class TunePlayer {

    private TunePlayer() {
    }

    public static void play(Player player, Tune tune) {
        if (player == null || tune == null || tune.isEmpty()) {
            return;
        }
        int offset = 0;
        for (TuneStep step : tune.steps) {
            Sound sound = step.toSound();
            if (offset <= 0) {
                player.playSound(sound);
            } else {
                int at = offset;
                MinecraftServer.getSchedulerManager().buildTask(() -> {
                    if (player.isOnline() && player.getInstance() != null) {
                        player.playSound(sound);
                    }
                }).delay(TaskSchedule.tick(at)).schedule();
            }
            offset += Math.max(0, step.delay);
        }
    }
}
