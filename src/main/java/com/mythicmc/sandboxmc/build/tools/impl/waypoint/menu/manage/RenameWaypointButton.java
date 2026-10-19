package com.mythicmc.sandboxmc.build.tools.impl.waypoint.menu.manage;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.storage.datainworld.waypoints.WaypointStorage;
import com.mythicmc.sandboxmc.build.tools.impl.waypoint.menu.WaypointMenu;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;


public class RenameWaypointButton implements ChestButton {
    private final WaypointMenu menu;
    private final WaypointStorage waypoint;

    private static final Material SIGN = Material.MANGROVE_SIGN;

    public RenameWaypointButton(WaypointMenu menu, WaypointStorage waypoint) {
        this.menu = menu;
        this.waypoint = waypoint;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);

        String beforeMM = waypoint.getNameMM();

        List<String> promptLines = Strings.lines("build.tools.impl.waypoint.menu.manage.rename-waypoint-button.prompt");
        String[] inputLines = SignUX.inputLines(promptLines.get(0), promptLines.get(1));
        SignUX.display(player.getPlayer(), SIGN.block(), inputLines, input -> {
            waypoint.withName(input[0]);
            String afterMM = waypoint.getNameMM();

            player.broadcast().send(MsgCat.TOOL,
                    NamedTextColor.GREEN, Strings.text("build.tools.impl.waypoint.menu.manage.rename-waypoint-button.msg.title"),
                    MiniText.mm(Strings.text("build.tools.impl.waypoint.menu.manage.rename-waypoint-button.msg.description", "before", beforeMM, "after", afterMM)),
                    SoundEvent.ENTITY_VILLAGER_WORK_CARTOGRAPHER, 1.4f);

            menu.reload();
            menu.display(player.getPlayer());
        });
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.tools.impl.waypoint.menu.manage.rename-waypoint-button.name"));

        List<Component> lore = new ArrayList<>();
        lore.add(MiniText.mm(Strings.text("build.tools.impl.waypoint.menu.manage.rename-waypoint-button.lore.name", "name", waypoint.getNameMM())));
        if (ThreadLocalRandom.current().nextInt(10) == 0) {
            lore.add(MiniText.mm(Strings.text("build.tools.impl.waypoint.menu.manage.rename-waypoint-button.lore.fancy")));
        }
        lore.add(Component.empty());

        lore.add(MiniText.mm(Strings.text("build.tools.impl.waypoint.menu.manage.rename-waypoint-button.lore.click")));

        return MenuStack.of(SIGN).name(name).lore(lore).build();
    }
}
