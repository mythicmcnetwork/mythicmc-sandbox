package com.mythicmc.sandboxmc.build.tools.generics;

import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.core.gui.support.PlayerTickCooldownMap;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.tools.click.ToolClick;
import net.minestom.server.sound.SoundEvent;

public class ToolSoundCd {
    private final PlayerTickCooldownMap cd = new PlayerTickCooldownMap(18);

    public void play(BuildPlayer player, ToolClick click, SoundEvent sound, Pitch pitch) {
        play(player, click, sound, pitch.compute());
    }

    public void play(BuildPlayer player, ToolClick click, SoundEvent sound, double pitch) {
        PlayerTickCooldownMap.Cooldown playerCd = cd.get(player.getPlayer());
        if (!playerCd.isOnCooldown()) {
            player.playSound(sound, pitch);
        }
        if (click.isRightClick()) {
            playerCd.cooldown();
        }
    }
}
