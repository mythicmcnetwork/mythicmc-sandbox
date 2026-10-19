package com.mythicmc.sandboxmc.build.tools.impl.fill.menu;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.tools.impl.fill.FillTool;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.build.tools.menus.ToolPatternSelectionButton;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;


public class FillSelectMaterialButton extends ToolPatternSelectionButton {
    private final FillTool tool;

    protected FillSelectMaterialButton(int slot, FillToolMenu menu) {
        super(menu, slot);
        this.tool = menu.getTool();
    }

    @Override
    public ItemStack renderButton(Player player) {
        FillTool.Settings settings = tool.getItemBound(itemRef.getItem());
        CreativePattern pattern = settings.getPattern();

        Component title = MiniText.mm(Strings.text("build.tools.impl.fill.menu.fill-select-material-button.title"));

        Lore lore = new Lore();
        ToolDataType.ITEM_BOUND.lore().forEach(lore::add);

        if (pattern == null) {
            lore.wrap(Strings.text("build.tools.impl.fill.menu.fill-select-material-button.lore.no-pattern"));
        } else {
            lore.add(MiniText.mm(Strings.text("build.tools.impl.fill.menu.fill-select-material-button.lore.fill-type", "type", String.valueOf(pattern.getType().getPropertyName()))));
            lore.add(pattern.lore());
        }
        lore.addEmpty();

        Strings.lines("build.tools.impl.fill.menu.fill-select-material-button.lore.ways").forEach(lore::add);
        lore.addEmpty();
        lore.add(getCallToAction(pattern));

        return settings.getIcon().name(title).lore(lore).glowing().build();
    }
}
