package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.mail.Mailbox;
import com.mythicmc.sandboxmc.core.skin.Skins;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;

public final class MembersEditor {

    private static HouseManager houses;
    private static Skins skins;
    private static Mailbox mail;

    public static void init(HouseManager houses, Skins skins, Mailbox mail) {
        MembersEditor.houses = houses;
        MembersEditor.skins = skins;
        MembersEditor.mail = mail;
    }

    public static void open(Player player) {
        if (houses == null) {
            return;
        }
        House house = houses.byInstance(player.getInstance());
        if (house == null) {
            Msg.cant(player, Strings.text("menu.members-editor.not-standing-in-house"));
            return;
        }
        if (!SandboxServices.canManage(player, house)) {
            Msg.cant(player, Strings.text("menu.members-editor.not-owner"));
            return;
        }
        new HouseMembersMenu(house, skins, mail, 0).open(player);
    }

    private MembersEditor() {
    }
}
