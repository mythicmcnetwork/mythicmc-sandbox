package com.mythicmc.sandboxmc.build.patterns.impl.grid.menu;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.impl.grid.GridPattern;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;


public class SwapGridPatternsButton implements ChestButton {
    private final GridPatternMenu menu;

    public SwapGridPatternsButton(GridPatternMenu menu) {
        this.menu = menu;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);
        GridPattern pattern = menu.getPattern();

        CreativePattern lines = pattern.getLines();
        CreativePattern inBetween = pattern.getInBetween();

        pattern = pattern.withLines(inBetween);
        pattern = pattern.withInBetween(lines);

        ToolDataType.PATTERN_BOUND.sendPit(player, MiniText.mm(Strings.text("build.patterns.impl.grid.menu.swap-grid-patterns-button.swapped")));

        menu.updateAndDisplay(player, pattern);
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.patterns.impl.grid.menu.swap-grid-patterns-button.title"));

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.patterns.impl.grid.menu.swap-grid-patterns-button.description"));
        lore.addEmpty();
        lore.add(Strings.text("build.patterns.impl.grid.menu.swap-grid-patterns-button.click-swap"));

        return MenuStack.of(Material.SWEET_BERRIES, name, lore);
    }
}
