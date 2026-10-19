package com.mythicmc.sandboxmc.build.patterns.menu;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.menu.patterns.PatternSelectionMenu;
import com.mythicmc.sandboxmc.build.menu.patterns.use.ChoosePatternMenu;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.RecursivePattern;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;



public class SelectPatternWithinPatternButton<T extends CreativePattern> implements ChestButton {
    private final EditPatternMenu<T> menu;
    private final PatternWithinPattern<T> patternWithinPattern;

    public SelectPatternWithinPatternButton(EditPatternMenu<T> menu, PatternWithinPattern<T> patternWithinPattern) {
        this.menu = menu;
        this.patternWithinPattern = patternWithinPattern;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);
        if (click.isRightClick()) {
            handleRightClick(player, click);
        } else {
            new PatternSelectionMenu(menu, this::onChoosePattern)
                    .parent(menu.getPattern())
                    .display(player.getPlayer());
        }
    }

    public void onChoosePattern(BuildPlayer player, CreativePattern chosen) {
        T pattern = menu.getPattern();
        T updated = patternWithinPattern.edit().apply(pattern, chosen);
        menu.updateAndDisplay(player, updated);
    }

    private void handleRightClick(BuildPlayer player, ButtonClick click) {
        T parent = menu.getPattern();
        CreativePattern pattern = patternWithinPattern.get().apply(parent);
        if (pattern == null || pattern instanceof SingleBlockPattern || !pattern.hasEditMenu()) {
            if (parent instanceof RecursivePattern recursive && recursive.hasReachedRecursionLimit()) {
                player.sendPit(NamedTextColor.RED, Strings.text("build.patterns.menu.select-pattern-within-pattern-button.pit.title"),
                        MiniText.mm(Strings.text("build.patterns.menu.select-pattern-within-pattern-button.pit.body")));
            } else {
                new ChoosePatternMenu(menu, this::onChoosePattern).display(player.getPlayer());
            }
        } else {
            ChestMenu editMenu = pattern.getType().createEditMenu(menu, pattern, this::onChoosePattern);
            editMenu.clickButton(player.getPlayer(), click);
        }
    }

    @Override
    public ItemStack renderButton(Player p) {
        T parent = menu.getPattern();
        CreativePattern pattern = patternWithinPattern.get().apply(parent);

        Component name = MiniText.mm("<title>" + String.valueOf(patternWithinPattern.name()));

        Lore lore = new Lore();
        patternWithinPattern.lore().forEach(lore::add);
        if (pattern != null) {
            lore.addEmpty();
            lore.add(MiniText.mm(Strings.text("build.patterns.menu.select-pattern-within-pattern-button.lore.selected", "name", pattern.getType().getPropertyName())));
            lore.add(pattern.lore());
        }

        lore.addEmpty();
        if (pattern == null || pattern instanceof SingleBlockPattern || !pattern.hasEditMenu()) {
            lore.add(Strings.text("build.patterns.menu.select-pattern-within-pattern-button.hint.pick"));
            lore.add(Strings.text("build.patterns.menu.select-pattern-within-pattern-button.hint.select-block"));
        } else {
            lore.add(Strings.text("build.patterns.menu.select-pattern-within-pattern-button.hint.edit-pattern"));
            lore.add(Strings.text("build.patterns.menu.select-pattern-within-pattern-button.hint.select-block"));
        }

        ItemBuilder2 builder = pattern == null
                ? MenuStack.of(patternWithinPattern.iconMat())
                : pattern.icon();

        return builder.name(name).lore(lore).build();
    }
}
