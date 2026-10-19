package com.mythicmc.sandboxmc.build.masks.menu.common;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.masks.MaskItem;
import com.mythicmc.sandboxmc.build.masks.MasksUnion;
import com.mythicmc.sandboxmc.build.masks.menu.EditMaskItemMenu;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;

import java.util.concurrent.ThreadLocalRandom;


public class ToggleUnionButton implements ChestButton {
    private final EditMaskItemMenu menu;

    public ToggleUnionButton(EditMaskItemMenu menu) {
        this.menu = menu;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);

        MaskItem maskItem = menu.getMaskItem();
        MasksUnion toggled = maskItem.getUnion().toggle();
        MaskItem edited = maskItem.withUnion(toggled);
        menu.updateMaskAndDisplay(player, edited);

        ToolDataType.MASK_BOUND.sendPit(player, MiniText.mm(Strings.text("build.masks.menu.common.toggle-union-button.switched", "union", toggled.getNameMM())));
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.masks.menu.common.toggle-union-button.name"));

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.masks.menu.common.toggle-union-button.description"));
        lore.addEmpty();

        MasksUnion union = menu.getMaskItem().getUnion();
        lore.add(MiniText.mm(Strings.text("build.masks.menu.common.toggle-union-button.union", "union", union.getNameMM())));
        String rule = switch (union) {
            case OR -> Strings.text("build.masks.menu.common.toggle-union-button.rule.or");
            case AND -> Strings.text("build.masks.menu.common.toggle-union-button.rule.and");
        };
        lore.add(MiniText.mm(Strings.text("build.masks.menu.common.toggle-union-button.rule-line", "rule", rule)));
        lore.addEmpty();

        lore.wrap(Strings.text("build.masks.menu.common.toggle-union-button.all-must-be-ok"));
        if (union == MasksUnion.AND) {
            lore.addEmpty();
            if (ThreadLocalRandom.current().nextInt(6) == 0) {
                lore.wrap(Strings.text("build.masks.menu.common.toggle-union-button.and-hint.rare"));
            } else {
                lore.wrap(Strings.text("build.masks.menu.common.toggle-union-button.and-hint.common"));
            }
        }
        lore.addEmpty();
        lore.add(Strings.text("build.masks.menu.common.toggle-union-button.cta"));

        return MenuStack.of(union.getIcon(), name, lore);
    }
}
