package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;

public final class HouseSettingsEditor {

    private static HouseManager houses;

    public static void init(HouseManager houses) {
        HouseSettingsEditor.houses = houses;
    }

    public static void open(Player player) {
        if (houses == null) {
            return;
        }
        House house = houses.byInstance(player.getInstance());
        if (house == null) {
            Msg.cant(player, Strings.text("menu.house-settings-editor.not-standing-in-sandbox"));
            return;
        }
        if (!SandboxServices.canManage(player, house)) {
            Msg.cant(player, Strings.text("menu.house-settings-editor.not-owner"));
            return;
        }
        new HouseSettingsMenu(house).open(player);
    }

    private HouseSettingsEditor() {
    }
}
