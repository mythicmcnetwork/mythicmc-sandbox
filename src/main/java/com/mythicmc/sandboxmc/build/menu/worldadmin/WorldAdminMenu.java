package com.mythicmc.sandboxmc.build.menu.worldadmin;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.autoupdate.AutoUpdateMenu;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.commands.menus.WorldAdminCommand;
import com.mythicmc.sandboxmc.build.menu.CreativeMainMenu;
import com.mythicmc.sandboxmc.build.menu.preferences.toggles.WorldStorageToggle;
import com.mythicmc.sandboxmc.build.menu.preferences.toggles.WorldStorageToggleButton;
import com.mythicmc.sandboxmc.build.menu.worldadmin.size.WorldSizeMenu;
import com.mythicmc.sandboxmc.build.menu.worldadmin.time.WorldTimeMenu;
import com.mythicmc.sandboxmc.build.menu.worldadmin.weather.WeatherMenu;
import com.mythicmc.sandboxmc.build.storage.datainworld.CreativeWorldStorage;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

public class WorldAdminMenu extends ChestMenu implements AutoUpdateMenu {
    public static final String ICON = "\uD83D\uDDFA"; // 🗺

    public static final WorldStorageToggle CAN_JOIN_WORLD = new WorldStorageToggle(
            Material.WARPED_FENCE_GATE, "<green>\uD83D\uDEA1", // 🚡
            Strings.text("build.menu.worldadmin.world-admin-menu.can-join-world.name"),
            MiniText.wrap(Strings.text("build.menu.worldadmin.world-admin-menu.can-join-world.description")),
            null,
            CreativeWorldStorage::canCommandJoin, CreativeWorldStorage::setCanCommandJoin);

    private final CreativeMainMenu parent;

    public WorldAdminMenu(CreativeMainMenu parent) {
        super(Strings.text("build.menu.worldadmin.world-admin-menu.title"), ChestSize.SIX);
        this.parent = parent;
    }

    @Override
    protected void registerButtons() {
        // Kloon's build-permits subsystem is not ported.
        reg(13, (java.util.function.Function<Integer, com.mythicmc.sandboxmc.core.gui.ChestButton>) slot -> new WorldStorageToggleButton(slot, CAN_JOIN_WORLD));
        reg(15, KickGuestsFromWorldButton::new);

        reg(29, new WorldTimeMenu(this));
        reg(31, new WeatherMenu(this));
        reg(33, new WorldSizeMenu(this));

        reg().goBack(parent);
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm("<light_purple>" + String.valueOf(ICON) + Strings.text("build.menu.worldadmin.world-admin-menu.button.title"));

        Lore lore = new Lore();
        lore.add(MiniText.mm("<cmd>" + String.valueOf(WorldAdminCommand.LABEL)));
        lore.addEmpty();
        lore.wrap(Strings.text("build.menu.worldadmin.world-admin-menu.lore.body"));
        lore.addEmpty();
        lore.add(MiniText.mm(Strings.text("build.menu.worldadmin.world-admin-menu.lore.click")));

        return MenuStack.of(Material.DECORATED_POT, name, lore);
    }

    @Override
    public boolean shouldReloadMenu() {
        return false;
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
