package com.mythicmc.sandboxmc.build.tools.generics;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.sound.SoundEvent;


public class ToolMessages {
    public static void sendRequireSelection(BuildPlayer player) {
        player.sendPit(NamedTextColor.RED, Strings.text("build.tools.generics.tool-messages.require-selection.title"),
                MiniText.mm(Strings.text("build.tools.generics.tool-messages.require-selection.body")));
        player.playSound(SoundEvent.ENTITY_BEE_HURT, 1.0);
    }

    public static void sendRequireConfiguration(BuildPlayer player) {
        player.sendPit(NamedTextColor.GOLD, Strings.text("build.tools.generics.tool-messages.require-configuration.title"),
                MiniText.mm(Strings.text("build.tools.generics.tool-messages.require-configuration.body")));
        player.sendPit(NamedTextColor.YELLOW, Strings.text("build.tools.generics.tool-messages.require-configuration.tip.title"),
                MiniText.mm(Strings.text("build.tools.generics.tool-messages.require-configuration.tip.body")));
        player.playSound(SoundEvent.ENTITY_BEE_HURT, 0.7);
    }
}
