package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.sound.Sounds;
import net.minestom.server.entity.Player;

import java.util.function.Consumer;

public final class StatsEditor {

    static final Consumer<Player> BACK = p -> new HouseManageMenu().open(p);

    private StatsEditor() {
    }

    public static void openStats(Player player) {
        House house = houseOf(player);
        if (house == null) {
            Sounds.fail(player);
            return;
        }
        new StatsMenu(house, player.getUuid(), 0).open(player);
    }

    public static void openLeaderboards(Player player) {
        House house = houseOf(player);
        if (house == null) {
            Sounds.fail(player);
            return;
        }
        new LeaderboardsMenu(house, 0).open(player);
    }

    static House houseOf(Player player) {
        return SandboxServices.houses().byInstance(player.getInstance());
    }

    static boolean isOwner(House house, Player player) {
        return house != null && Access.can(player, Capability.SCRIPTING);
    }
}
