package com.mythicmc.sandboxmc.build.menu.preferences;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.commands.NightVisionCommand;
import com.mythicmc.sandboxmc.build.commands.WorldBorderCommand;
import com.mythicmc.sandboxmc.build.menu.preferences.messaging.MessagingPreferencesProxy;
import com.mythicmc.sandboxmc.build.menu.preferences.selectioncolor.SelectionColorsMenu;
import com.mythicmc.sandboxmc.build.menu.preferences.toggles.PlayerStorageToggle;
import com.mythicmc.sandboxmc.build.menu.preferences.toggles.PlayerStorageToggleButton;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.storage.playerdata.CreativePlayerStorage;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.tools.snipe.settings.menu.SnipeSettingsMenu;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.function.Function;

public class CreativePreferencesMenu extends ChestMenu {
    public static final String ICON = "\uD83D\uDEDD"; // 🛝

    private final ChestMenu parent;
    private final boolean canRightClick;

    public static final PlayerStorageToggle NIGHT_VISION_TOGGLE = new PlayerStorageToggle(
            Material.SOUL_LANTERN, "<dark_purple>\uD83E\uDD87", // 🦇
            Strings.text("build.menu.preferences.creative-preferences-menu.night-vision.name"),
            MiniText.wrap(Strings.text("build.menu.preferences.creative-preferences-menu.night-vision.description")),
            NightVisionCommand.SHORT_LABEL,
            CreativePlayerStorage::hasNightVision, CreativePlayerStorage::setNightVision);

    public static final PlayerStorageToggle RENDER_WORLD_BORDER = new PlayerStorageToggle(
            Material.SOUL_CAMPFIRE, "<aqua>\uD83C\uDF10", // 🌐
            Strings.text("build.menu.preferences.creative-preferences-menu.world-border.name"),
            MiniText.wrap(Strings.text("build.menu.preferences.creative-preferences-menu.world-border.description")),
            WorldBorderCommand.LABEL,
            CreativePlayerStorage::isRenderingWorldBorder, CreativePlayerStorage::setRenderingWorldBorder
    );

    public static final PlayerStorageToggle SPAWN_ON_LAST_LOCATION = new PlayerStorageToggle(
            Material.RED_BED, "<red>\uD83D\uDC23", // 🐣
            Strings.text("build.menu.preferences.creative-preferences-menu.spawn-last-location.name"),
            MiniText.wrap(Strings.text("build.menu.preferences.creative-preferences-menu.spawn-last-location.description")),
            null,
            CreativePlayerStorage::isSpawningOnLastLocation, CreativePlayerStorage::setSpawningOnLastLocation
    );

    public CreativePreferencesMenu(ChestMenu parent, boolean canRightClick) {
        super((String.valueOf(ICON) + Strings.text("build.menu.preferences.creative-preferences-menu.title")));
        this.parent = parent;
        this.canRightClick = canRightClick;
    }

    @Override
    public void clickButton(Player player, ButtonClick click) {
        // General settings menu is not shipped; right-click falls through to the standard open.
        super.clickButton(player, click);
    }

    @Override
    protected void registerButtons() {
        reg(10, FlySpeedButton::new);
        reg(11, WalkSpeedButton::new);
        reg(12, SpeedEffectButton::new);
        reg(13, (Function<Integer, ChestButton>) slot -> new PlayerStorageToggleButton(slot, NIGHT_VISION_TOGGLE) {
            @Override
            public void onValueChange(Player p, boolean nightVision) {
                super.onValueChange(p, nightVision);
                NightVisionCommand.applyNightVision(BuildPlayer.of(p));
            }
        });

        reg(15, new SnipeSettingsMenu(this));
        reg(16, new MessagingPreferencesProxy(this));

        reg(32, (Function<Integer, ChestButton>) slot -> new PlayerStorageToggleButton(slot, SPAWN_ON_LAST_LOCATION));

        reg(34, (Function<Integer, ChestButton>) slot -> new PlayerStorageToggleButton(slot, RENDER_WORLD_BORDER) {
            @Override
            public void onValueChange(Player p, boolean render) {
                super.onValueChange(p, render);
                WorldBorderCommand.applyWorldBorder(BuildPlayer.of(p));
            }
        });

        reg(28, HandBufferingTimeButton::new);
        reg(30, new SelectionColorsMenu(this));

        reg().goBack(parent);
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm("<dark_green>" + String.valueOf(ICON) + Strings.text("build.menu.preferences.creative-preferences-menu.button.title"));

        Lore lore = new Lore();
        lore.add(Strings.text("build.menu.preferences.creative-preferences-menu.lore.header"));
        lore.addEmpty();

        lore.wrap(Strings.text("build.menu.preferences.creative-preferences-menu.lore.body"));
        lore.addEmpty();

        if (canRightClick) {
            lore.add(Strings.text("build.menu.preferences.creative-preferences-menu.lore.right-click"));
            lore.add(Strings.text("build.menu.preferences.creative-preferences-menu.lore.left-click-tune"));
        } else {
            lore.add(Strings.text("build.menu.preferences.creative-preferences-menu.lore.click-tune"));
        }

        return MenuStack.of(Material.LIME_CANDLE, name, lore);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
