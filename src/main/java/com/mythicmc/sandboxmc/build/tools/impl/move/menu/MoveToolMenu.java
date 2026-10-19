package com.mythicmc.sandboxmc.build.tools.impl.move.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.tools.impl.move.MoveTool;
import com.mythicmc.sandboxmc.build.tools.menus.CreativeToolMenu;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.menus.toggles.ToolToggle;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;


public class MoveToolMenu extends CreativeToolMenu<MoveTool> {
    public static final ToolToggle<MoveTool.Settings> IGNORE_AIR = new ToolToggle<>(
            Material.FEATHER, Strings.text("build.tools.impl.move.menu.move-tool-menu.ignore-air.title"),
            MiniText.wrap(Strings.text("build.tools.impl.move.menu.move-tool-menu.ignore-air.description")),
            MoveTool.Settings::isIgnorePasteAir, MoveTool.Settings::setIgnorePasteAir);

    public static final ToolToggle<MoveTool.Settings> IGNORE_MASKS = new ToolToggle<>(
            Material.DRAGON_HEAD, Strings.text("build.tools.impl.move.menu.move-tool-menu.ignore-masks.title"),
            MiniText.wrap(Strings.text("build.tools.impl.move.menu.move-tool-menu.ignore-masks.description")),
            MoveTool.Settings::isIgnoreMasks, MoveTool.Settings::setIgnoreMasks);

    public static final ToolToggle<MoveTool.Settings> CUT = new ToolToggle<>(
            Material.SHEARS, Strings.text("build.tools.impl.move.menu.move-tool-menu.cut.title"),
            MiniText.wrap(Strings.text("build.tools.impl.move.menu.move-tool-menu.cut.description")),
            MoveTool.Settings::isCut, MoveTool.Settings::setCut);

    public MoveToolMenu(MoveTool tool, ItemRef itemRef) {
        super(tool, itemRef);
    }

    @Override
    protected void registerButtons() {
        reg(11, new MoveDistanceButton(11, this));

        regSettingToggle(15, CUT);

        regSettingToggle(30, IGNORE_AIR);
        regSettingToggle(32, IGNORE_MASKS);

    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
