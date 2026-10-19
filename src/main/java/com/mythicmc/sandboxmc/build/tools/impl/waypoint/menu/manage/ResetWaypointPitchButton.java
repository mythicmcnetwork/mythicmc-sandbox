package com.mythicmc.sandboxmc.build.tools.impl.waypoint.menu.manage;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.storage.datainworld.waypoints.WaypointStorage;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.List;


public class ResetWaypointPitchButton implements ChestButton {
    private final int slot;
    private final WaypointStorage waypoint;

    public ResetWaypointPitchButton(int slot, WaypointStorage waypoint) {
        this.slot = slot;
        this.waypoint = waypoint;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);
        if (waypoint.getPosition().pitch() == 0) {
            return;
        }


        Pos position = waypoint.getPosition();
        waypoint.withPosition(position.withPitch(0));

        player.broadcast().send(MsgCat.TOOL, NamedTextColor.GREEN, Strings.text("build.tools.impl.waypoint.menu.manage.reset-waypoint-pitch-button.msg.title"),
                MiniText.mm(Strings.text("build.tools.impl.waypoint.menu.manage.reset-waypoint-pitch-button.msg.description", "name", waypoint.getNameMM())));
        ChestMenuInv.rerenderButton(slot, p);
    }

    @Override
    public ItemStack renderButton(Player player) {
        if (waypoint.getPosition().pitch() == 0) {
            return ItemStack.AIR;
        }

        Component name = MiniText.mm(Strings.text("build.tools.impl.waypoint.menu.manage.reset-waypoint-pitch-button.name"));

        List<Component> lore = MiniText.wrap(Strings.text("build.tools.impl.waypoint.menu.manage.reset-waypoint-pitch-button.lore.description"));
        lore.add(Component.empty());
        lore.add(MiniText.mm(Strings.text("build.tools.impl.waypoint.menu.manage.reset-waypoint-pitch-button.lore.click")));

        return MenuStack.of(Material.SPYGLASS).name(name).lore(lore).build();
    }
}
