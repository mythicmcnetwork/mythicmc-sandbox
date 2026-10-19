package com.mythicmc.sandboxmc.build.tools.impl.path.menu;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.ItemBoundNumberButton;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.NumberInput;
import com.mythicmc.sandboxmc.build.tools.impl.path.PathTool;
import com.mythicmc.sandboxmc.build.tools.menus.CreativeToolMenu;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.menus.ToolPatternSelectionButton;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.item.Material;

public class PathToolMenu extends CreativeToolMenu<PathTool> {
    public static final NumberInput<PathTool.Settings> WIDTH = NumberInput.consumerInt(
            Material.COPPER_GRATE, NamedTextColor.GOLD,
            Strings.text("build.tools.impl.path.menu.path-tool-menu.width.title"),
            MiniText.wrap(Strings.text("build.tools.impl.path.menu.path-tool-menu.width.description")),
            PathTool.Settings.DEFAULT_WIDTH, 1, 64,
            PathTool.Settings::getWidth, PathTool.Settings::setWidth);

    public static final NumberInput<PathTool.Settings> HEIGHT = NumberInput.consumerInt(
            Material.COPPER_BULB, NamedTextColor.GOLD,
            Strings.text("build.tools.impl.path.menu.path-tool-menu.height.title"),
            MiniText.wrap(Strings.text("build.tools.impl.path.menu.path-tool-menu.height.description")),
            PathTool.Settings.DEFAULT_HEIGHT, 0, 64,
            PathTool.Settings::getHeight, PathTool.Settings::setHeight);

    public PathToolMenu(PathTool tool, ItemRef itemRef) {
        super(tool, itemRef);
    }

    @Override
    protected void registerButtons() {
        reg(11, (Integer slot) -> new ToolPatternSelectionButton(this, slot));
        reg(13, (Integer slot) -> new ItemBoundNumberButton<>(slot, this, WIDTH));
        reg(15, (Integer slot) -> new ItemBoundNumberButton<>(slot, this, HEIGHT));
    }
}
