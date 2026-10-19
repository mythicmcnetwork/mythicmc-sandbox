package com.mythicmc.sandboxmc.build.tools.snipe.settings.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.commands.snipe.SnipeCommand;
import com.mythicmc.sandboxmc.build.commands.snipe.SnipeIgnoreCommand;
import com.mythicmc.sandboxmc.build.menu.preferences.toggles.PlayerStorageToggle;
import com.mythicmc.sandboxmc.build.menu.preferences.toggles.PlayerStorageToggleButton;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.build.tools.snipe.settings.menu.anchors.RangeAnchorsProxy;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.function.Function;


public class SnipeSettingsMenu extends ChestMenu {
    public static final String ICON = "\uD83D\uDEF0"; // 🛰

    private final ChestMenu parent;

    public static final PlayerStorageToggle IGNORE_BLOCKS = new PlayerStorageToggle(
            Material.GLASS, null, Strings.text("build.tools.snipe.settings.menu.snipe-settings-menu.ignore-blocks.name"),
            MiniText.wrap(Strings.text("build.tools.snipe.settings.menu.snipe-settings-menu.ignore-blocks.description")),
            SnipeIgnoreCommand.FULL,
            storage -> storage.getSnipe().isIgnoreBlocks(),
            (storage, value) -> storage.getSnipe().setIgnoreBlocks(value));

    public SnipeSettingsMenu(ChestMenu parent) {
        super(Strings.text("build.tools.snipe.settings.menu.snipe-settings-menu.title"), ChestSize.FOUR);
        this.parent = parent;
    }

    @Override
    protected void registerButtons() {
        reg(11, RangeInputButton::new);
        reg(13, (Function<Integer, ChestButton>) slot -> new PlayerStorageToggleButton(slot, IGNORE_BLOCKS));
        reg(15, new RangeAnchorsProxy(this));

        reg().goBack(parent);
    }

    @Override
    public ItemStack renderButton(Player p) {
        BuildPlayer player = BuildPlayer.of(p);

        Component name = MiniText.mm("<light_purple>" + String.valueOf(ICON) + " <title>" + Strings.text("build.tools.snipe.settings.menu.snipe-settings-menu.title"));

        Lore lore = new Lore();
        lore.add(ToolDataType.PLAYER_BOUND.getLoreSubtitle());
        lore.add(MiniText.mm("<cmd>" + String.valueOf(SnipeCommand.LABEL)));
        lore.addEmpty();
        lore.wrap(Strings.text("build.tools.snipe.settings.menu.snipe-settings-menu.description"));
        lore.addEmpty();

        double range = player.getSnipe().getRange();
        lore.add(MiniText.mm(Strings.text("build.tools.snipe.settings.menu.snipe-settings-menu.range", "range", NumberFmt.NO_DECIMAL.format(range))));

        lore.addEmpty();
        lore.add(Strings.text("build.tools.snipe.settings.menu.snipe-settings-menu.cta"));

        return MenuStack.of(Material.BREEZE_ROD, name, lore);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
