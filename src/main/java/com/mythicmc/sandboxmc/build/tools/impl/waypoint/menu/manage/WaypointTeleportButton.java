package com.mythicmc.sandboxmc.build.tools.impl.waypoint.menu.manage;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.storage.datainworld.waypoints.WaypointStorage;
import com.mythicmc.sandboxmc.build.tools.impl.waypoint.menu.WaypointMenu;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;


public class WaypointTeleportButton implements ChestButton {
    private final WaypointStorage waypoint;

    public WaypointTeleportButton(WaypointStorage waypoint) {
        this.waypoint = waypoint;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);
        p.closeInventory();
        waypoint.teleport(player);
    }

    @Override
    public ItemStack renderButton(Player p) {
        BuildPlayer player = BuildPlayer.of(p);

        Component name = MiniText.mm(Strings.text("build.tools.impl.waypoint.menu.manage.waypoint-teleport-button.name"));

        List<Component> lore = new ArrayList<>();
        lore.add(MiniText.mm("<can_undo>"));
        lore.add(Component.empty());
        lore.addAll(WaypointMenu.getWaypointInfo(waypoint, player));
        lore.add(Component.empty());
        lore.add(MiniText.mm(Strings.text("build.tools.impl.waypoint.menu.manage.waypoint-teleport-button.lore.click")));

        Material icon = waypoint.getColor().getMaterial();
        return MenuStack.of(icon).name(name).lore(lore).build();
    }
}
