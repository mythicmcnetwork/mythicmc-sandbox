package com.mythicmc.sandboxmc.build.tools.impl.waypoint.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.commands.tools.WaypointsCommand;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.storage.datainworld.waypoints.WaypointColor;
import com.mythicmc.sandboxmc.build.storage.datainworld.waypoints.WaypointStorage;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.build.support.PointFmt;
import com.mythicmc.sandboxmc.build.tools.impl.waypoint.menu.manage.*;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;


public class WaypointMenu extends ChestMenu {
    private final ChestMenu parent;
    private final WaypointStorage waypoint;

    public WaypointMenu(ChestMenu parent, WaypointStorage waypoint) {
        super(waypoint.getName(), ChestSize.FOUR);
        this.parent = parent;
        this.waypoint = waypoint;

        setTitleFunction(p -> MiniText.mm(Strings.text("build.tools.impl.waypoint.menu.waypoint-menu.title", "name", waypoint.getName())));
    }

    @Override
    protected void registerButtons() {
        reg(11, new WaypointTeleportButton(waypoint));
        reg(13, new RenameWaypointButton(this, waypoint));
        reg(15, new RemoveWaypointButton(parent, waypoint));

        reg().goBack(parent);
        reg(size.minus(3), (java.util.function.Function<Integer, com.mythicmc.sandboxmc.core.gui.ChestButton>) slot -> new ResetWaypointPitchButton(slot, waypoint));

        reg(size.bottomCenter() + 1, (java.util.function.Function<Integer, com.mythicmc.sandboxmc.core.gui.ChestButton>) slot -> new ToggleWorldSpawnButton(waypoint, slot));
    }

    @Override
    public void clickButton(Player player, ButtonClick click) {
        if (click.isRightClick()) {
            player.closeInventory();
            waypoint.teleport(BuildPlayer.of(player));
            return;
        }

        super.clickButton(player, click);
    }

    @Override
    public ItemStack renderButton(Player p) {
        BuildPlayer player = BuildPlayer.of(p);

        WaypointColor wpColor = waypoint.getColor();

        TextColor textColor = wpColor.getTextColor();
        Component name = MiniText.mm("<" + String.valueOf(textColor.asHexString()) + ">" + String.valueOf(waypoint.getName()));

        List<Component> lore = new ArrayList<>();
        lore.add(MiniText.mm("<cmd>" + String.valueOf(WaypointsCommand.LABEL_SHORT) + " " + String.valueOf(waypoint.getName())));
        lore.add(Component.empty());
        lore.addAll(getWaypointInfo(waypoint, player));
        lore.add(Component.empty());

        if (player.getUuid().equals(waypoint.getOwnerId())) {
            lore.add(MiniText.mm(Strings.text("build.tools.impl.waypoint.menu.waypoint-menu.lore.placed-by-you")));
        } else {
            lore.add(MiniText.mm(Strings.text("build.tools.impl.waypoint.menu.waypoint-menu.lore.placed-by", "owner", waypoint.getOwnerName())));
        }
        lore.add(Component.empty());

        lore.add(MiniText.mm(Strings.text("build.tools.impl.waypoint.menu.waypoint-menu.lore.click-teleport")));
        lore.add(MiniText.mm(Strings.text("build.tools.impl.waypoint.menu.waypoint-menu.lore.click-manage")));

        return MenuStack.of(wpColor.getMaterial()).name(name).lore(lore).build();
    }

    public static List<Component> getWaypointInfo(WaypointStorage waypoint, BuildPlayer player) {
        Pos pos = waypoint.getPosition();
        NumberFormat noDec = NumberFmt.NO_DECIMAL;

        List<Component> lore = new ArrayList<>();
        lore.add(MiniText.mm(Strings.text("build.tools.impl.waypoint.menu.waypoint-menu.lore.position", "pos", PointFmt.fmt10k(pos))));
        lore.add(MiniText.mm(Strings.text("build.tools.impl.waypoint.menu.waypoint-menu.lore.rotation",
                "yaw", noDec.format(pos.yaw()), "pitch", noDec.format(pos.pitch()))));

        CreativeInstance instance = player.getInstance();

        double distFromPlayer = pos.distance(player.getPosition());
        double distFromCenter = pos.distance(instance.getWorldCenter());
        lore.add(MiniText.mm(Strings.text("build.tools.impl.waypoint.menu.waypoint-menu.lore.dist-from-you", "dist", NumberFmt.ONE_DECIMAL.format(distFromPlayer))));
        lore.add(MiniText.mm(Strings.text("build.tools.impl.waypoint.menu.waypoint-menu.lore.dist-from-center", "dist", NumberFmt.ONE_DECIMAL.format(distFromCenter))));
        return lore;
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
