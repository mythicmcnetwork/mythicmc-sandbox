package com.mythicmc.sandboxmc.build.tools.impl.stack.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.ItemBoundNumberButton;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.NumberInput;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.tools.impl.stack.StackTool;
import com.mythicmc.sandboxmc.build.tools.menus.CreativeToolMenu;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.menus.toggles.ToolToggle;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.item.Material;


public class StackToolMenu extends CreativeToolMenu<StackTool> {
    public static final NumberInput<StackTool.Settings> STACKS = NumberInput.consumerInt(
            Material.TRIDENT, NamedTextColor.GOLD,
            Strings.text("build.tools.impl.stack.menu.stack-tool-menu.stacks.name"),
            MiniText.wrap(Strings.text("build.tools.impl.stack.menu.stack-tool-menu.stacks.lore")),
            1, 1, 15,
            StackTool.Settings::getStacks, StackTool.Settings::setStacks);

    public static final NumberInput<StackTool.Settings> OFFSET = NumberInput.consumerInt(
            Material.FEATHER, NamedTextColor.GREEN,
            Strings.text("build.tools.impl.stack.menu.stack-tool-menu.offset.name"),
            MiniText.wrap(Strings.text("build.tools.impl.stack.menu.stack-tool-menu.offset.lore")),
            1, 1, 64,
            StackTool.Settings::getOffset, StackTool.Settings::setOffset);

    public static final ToolToggle<StackTool.Preferences> AUTO_SELECT = new ToolToggle<>(
            Material.LEAD,
            Strings.text("build.tools.impl.stack.menu.stack-tool-menu.auto-select.name"),
            MiniText.wrap(Strings.text("build.tools.impl.stack.menu.stack-tool-menu.auto-select.lore")),
            StackTool.Preferences::isAdjustSelection, StackTool.Preferences::setAdjustSelection);

    public StackToolMenu(StackTool tool, ItemRef itemRef) {
        super(tool, itemRef);
    }

    @Override
    protected void registerButtons() {
        reg(11, (Integer slot) -> new ItemBoundNumberButton<>(slot, this, STACKS));
        reg(15, (Integer slot) -> new ItemBoundNumberButton<>(slot, this, OFFSET));

        regPreferenceToggle(31, AUTO_SELECT);

    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
