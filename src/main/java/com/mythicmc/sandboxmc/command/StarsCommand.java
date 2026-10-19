package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.stars.StarService;
import com.mythicmc.sandboxmc.stars.StarsMenu;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

public final class StarsCommand extends Command implements Gated {

    public StarsCommand(StarService stars, HouseManager houses) {
        super("stars");

        setDefaultExecutor((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("command.stars-command.player-only"));
                return;
            }
            new StarsMenu(stars, houses, player).open(player);
        });
    }

    @Override
    public MenuGate gate() {
        return MenuGate.open("opens the Stars menu, which gates itself");
    }
}
