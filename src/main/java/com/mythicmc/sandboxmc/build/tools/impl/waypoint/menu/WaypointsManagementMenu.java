package com.mythicmc.sandboxmc.build.tools.impl.waypoint.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.builtin.StaticButton;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.commands.tools.WaypointsCommand;
import com.mythicmc.sandboxmc.build.menu.tools.ToolPickupButton;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.storage.datainworld.waypoints.WaypointColor;
import com.mythicmc.sandboxmc.build.storage.datainworld.waypoints.WaypointStorage;
import com.mythicmc.sandboxmc.build.storage.datainworld.waypoints.WaypointsStorage;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.support.RandUtil;
import com.mythicmc.sandboxmc.build.tools.impl.waypoint.WaypointsTool;
import com.mythicmc.sandboxmc.build.tools.menus.toggles.ToolPreferenceToggleButton;
import com.mythicmc.sandboxmc.build.tools.menus.toggles.ToolToggle;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;


public class WaypointsManagementMenu extends ChestMenu {
    public static final String ICON = "⚐"; // ⚐

    private final ChestMenu parent;
    private final BuildPlayer player;

    public static final ToolToggle<WaypointsTool.Preferences> ALWAYS_SHOW_WAYPOINTS = new ToolToggle<>(
            Material.GLOW_BERRIES, Strings.text("build.tools.impl.waypoint.menu.waypoints-management-menu.always-show.name"),
            MiniText.wrap(Strings.text("build.tools.impl.waypoint.menu.waypoints-management-menu.always-show.lore")),
            WaypointsTool.Preferences::isAlwaysShowingWaypoints, WaypointsTool.Preferences::setAlwaysShowingWaypoints);

    public WaypointsManagementMenu(ChestMenu parent, BuildPlayer player) {
        super((String.valueOf(ICON) + Strings.text("build.tools.impl.waypoint.menu.waypoints-management-menu.title")));
        this.parent = parent;
        this.player = player;
    }

    @Override
    protected void registerButtons() {
        WaypointsStorage waypointsStorage = player.getInstance().getWorldStorage().getWaypoints();
        List<WaypointStorage> waypoints = new ArrayList<>(waypointsStorage.getList());
        waypoints.sort(Comparator.comparingLong(WaypointStorage::getTimestamp).reversed());

        if (waypoints.isEmpty()) {
            reg(22, new StaticButton(MenuStack.of(Material.BLACK_STAINED_GLASS)
                    .name(MiniText.mm(Strings.text("build.tools.impl.waypoint.menu.waypoints-management-menu.empty.name")))
                    .lore(MiniText.wrap(Strings.text("build.tools.impl.waypoint.menu.waypoints-management-menu.empty.lore")))));
        } else {
            ChestLayouts.INSIDE.distribute(waypoints, (slot, waypoint) -> {
                reg(slot, new WaypointMenu(this, waypoint));
            });
        }

        reg().goBack(parent);

        WaypointsTool waypointTool = player.getCreative().getWaypointTool();

        reg(size.bottomCenter() - 1, (java.util.function.Function<Integer, com.mythicmc.sandboxmc.core.gui.ChestButton>) slot -> new ToolPreferenceToggleButton<>(slot, waypointTool, ALWAYS_SHOW_WAYPOINTS));
        reg(size.bottomCenter() + 1, new ToolPickupButton(waypointTool));
    }

    @Override
    public ItemStack renderButton(Player player) {
        WaypointColor randomColor = RandUtil.getRandom(WaypointColor.LIST);

        String flagColor = randomColor.getTextColor().asHexString();
        Component name = MiniText.mm("<" + String.valueOf(flagColor) + ">" + String.valueOf(ICON)
                + Strings.text("build.tools.impl.waypoint.menu.waypoints-management-menu.name"));

        List<Component> lore = new ArrayList<>();
        lore.add(MiniText.mm("<cmd>" + String.valueOf(WaypointsCommand.LABEL)));
        lore.add(Component.empty());
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.waypoint.menu.waypoints-management-menu.lore.description")));
        lore.add(Component.empty());
        lore.add(MiniText.mm(Strings.text("build.tools.impl.waypoint.menu.waypoints-management-menu.lore.click")));

        return MenuStack.of(randomColor.getMaterial()).name(name).lore(lore).build();
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
