package com.mythicmc.sandboxmc.session;

import com.mythicmc.sandboxmc.command.CreditsCommand;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;

public final class Welcome {

    public static void sendFirstTime(Player player) {
        Msg.blank(player);
        Msg.success(player, Strings.text(player, "session.welcome.spawned"));
        Msg.line(player, Strings.text(player, "session.welcome.slot-count", "count", HouseManager.MAX_SLOTS));
        Msg.blank(player);
        Msg.line(player, Strings.text(player, "session.welcome.command", "max", HouseManager.MAX_SLOTS));
        Msg.blank(player);
        Msg.tip(player, Strings.text(player, "session.welcome.first-block"));
        Msg.blank(player);
        // Required by the license's attribution terms.
        Msg.line(player, CreditsCommand.text(player, "credit"));
        Msg.blank(player);
    }

    private Welcome() {
    }
}
