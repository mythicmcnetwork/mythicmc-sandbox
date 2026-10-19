package com.mythicmc.sandboxmc.build.tools.impl.waypoint.menu.manage;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.build.support.TimeFmt;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.storage.datainworld.waypoints.WaypointStorage;
import com.mythicmc.sandboxmc.build.storage.datainworld.waypoints.WaypointsStorage;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.impl.waypoint.changes.RemoveWaypointChange;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.build.ux.messaging.SentMessage;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.ArrayList;
import java.util.List;


public class RemoveWaypointButton implements ChestButton {
    private final ChestMenu menu;
    private final WaypointStorage waypoint;

    public RemoveWaypointButton(ChestMenu menu, WaypointStorage waypoint) {
        this.menu = menu;
        this.waypoint = waypoint;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);

        Entity waypointEntity = player.getInstance().getEntityByUuid(waypoint.getUuid());
        if (waypointEntity != null) {
            waypointEntity.remove();
        }

        WaypointsStorage waypoints = player.getInstance().getWorldStorage().getWaypoints();
        waypoints.remove(waypoint);

        SentMessage sentMsg = player.broadcast().send(MsgCat.TOOL,
                NamedTextColor.RED, Strings.text("build.tools.impl.waypoint.menu.manage.remove-waypoint-button.msg.title"),
                MiniText.mm(Strings.text("build.tools.impl.waypoint.menu.manage.remove-waypoint-button.msg.description",
                        "hex", waypoint.getTextColor().asHexString(), "name", waypoint.getName())),
                SoundEvent.BLOCK_BEACON_DEACTIVATE, Pitch.base(1.6).addRand(0.4));

        player.addToHistory(CreativeToolType.WAYPOINTS, Strings.text("build.tools.impl.waypoint.menu.manage.remove-waypoint-button.history.title"),
                sentMsg, new RemoveWaypointChange(waypoint));

        menu.reload();
        menu.display(player.getPlayer());
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.tools.impl.waypoint.menu.manage.remove-waypoint-button.name"));

        List<Component> lore = new ArrayList<>();
        lore.add(MiniText.mm("<can_undo>"));
        lore.add(Component.empty());
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.waypoint.menu.manage.remove-waypoint-button.lore.description")));
        lore.add(Component.empty());
        if (waypoint.getLastUse() == 0) {
            lore.add(MiniText.mm(Strings.text("build.tools.impl.waypoint.menu.manage.remove-waypoint-button.lore.last-use.never")));
        } else {
            lore.add(MiniText.mm(Strings.text("build.tools.impl.waypoint.menu.manage.remove-waypoint-button.lore.last-use.time", "time", TimeFmt.naturalTime(waypoint.getLastUse()))));
        }
        lore.add(Component.empty());
        lore.add(MiniText.mm(Strings.text("build.tools.impl.waypoint.menu.manage.remove-waypoint-button.lore.click")));

        return MenuStack.of(Material.LAVA_BUCKET).name(name).lore(lore).build();
    }
}
