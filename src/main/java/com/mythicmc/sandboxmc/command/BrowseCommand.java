package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.house.PublicListing;
import com.mythicmc.sandboxmc.menu.BrowseMenu;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

import java.util.List;

public final class BrowseCommand extends Command implements Gated {

    public BrowseCommand(HouseManager houses) {
        super("browse", "featured", "discover");

        setDefaultExecutor((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("command.browse-command.only-players"));
                return;
            }
            Msg.info(player, Strings.text("command.browse-command.finding"));
            // Disk scan off the tick, then open the GUI on the tick.
            Thread.startVirtualThread(() -> {
                List<PublicListing> listings = houses.browseAll();
                long now = System.currentTimeMillis();
                player.scheduler().scheduleNextTick(() -> {
                    if (player.isOnline()) {
                        new BrowseMenu(houses, listings, now).open(player);
                    }
                });
            });
        });
    }

    @Override
    public MenuGate gate() {
        return MenuGate.open("opens the Browse menu, which gates itself");
    }
}
