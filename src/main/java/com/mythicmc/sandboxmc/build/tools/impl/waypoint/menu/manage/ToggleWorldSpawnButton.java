package com.mythicmc.sandboxmc.build.tools.impl.waypoint.menu.manage;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.builtin.ToggleButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.RespawnCommand;
import com.mythicmc.sandboxmc.build.storage.datainworld.waypoints.WaypointStorage;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.List;


public class ToggleWorldSpawnButton extends ToggleButton {
    private final WaypointStorage waypoint;
    private final int slot;

    public ToggleWorldSpawnButton(WaypointStorage waypoint, int slot) {
        this.waypoint = waypoint;
        this.slot = slot;
    }

    @Override
    public boolean isEnabled(Player player) {
        return waypoint.isWorldSpawn();
    }

    @Override
    public void setEnabled(Player p, boolean enabled) {
        BuildPlayer player = BuildPlayer.of(p);
        CreativeInstance instance = player.getInstance();

        if (enabled) {
            instance.getWorldStorage().getWaypoints().getList().forEach(waypoint -> {
                waypoint.withWorldSpawn(false);
            });
        }

        waypoint.withWorldSpawn(enabled);
    }

    @Override
    public void onValueChange(Player p, boolean newValue) {
        BuildPlayer player = BuildPlayer.of(p);
        ChestMenuInv.rerenderButton(slot, player.getPlayer());

        if (newValue) {
            player.broadcast().send(MsgCat.TOOL,
                    NamedTextColor.LIGHT_PURPLE, Strings.text("build.tools.impl.waypoint.menu.manage.toggle-world-spawn-button.msg.title"),
                    MiniText.mm(Strings.text("build.tools.impl.waypoint.menu.manage.toggle-world-spawn-button.msg.description", "name", waypoint.getNameMM())),
                    SoundEvent.ENTITY_VILLAGER_WORK_CLERIC, Pitch.rng(1.5, 0.3));
        } else {
            player.playSound(SoundEvent.BLOCK_FUNGUS_PLACE, 0.5);
        }
    }

    @Override
    public boolean canSeeButton(Player p) {
        BuildPlayer player = BuildPlayer.of(p);
        CreativeInstance instance = player.getInstance();
        return instance.getWorldDef().ownership().isOwner(player);
    }

    @Override
    public Material getIconMaterial(boolean enabled) {
        return Material.RED_BED;
    }

    @Override
    public String getName() {
        return Strings.text("build.tools.impl.waypoint.menu.manage.toggle-world-spawn-button.name");
    }

    @Override
    public List<Component> getDescription() {
        Lore lore = new Lore();
        lore.wrap(Strings.text("build.tools.impl.waypoint.menu.manage.toggle-world-spawn-button.lore.description"));
        lore.addEmpty();
        lore.wrap(Strings.text("build.tools.impl.waypoint.menu.manage.toggle-world-spawn-button.lore.respawn", "command", RespawnCommand.LABEL));
        return lore.asList();
    }
}
