package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.stars.StarService;
import com.mythicmc.sandboxmc.stars.StarsMenu;

public final class StarsCommand extends SandboxCommands.PlayerCommand {
    public StarsCommand(StarService stars, HouseManager houses) {
        super(MenuGate.open("opens the Stars menu, which gates itself"), "command.stars-command.player-only",
                player -> new StarsMenu(stars, houses, player).open(player), "stars");
    }
}
