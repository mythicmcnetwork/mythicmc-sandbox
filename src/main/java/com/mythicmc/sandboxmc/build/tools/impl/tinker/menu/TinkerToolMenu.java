package com.mythicmc.sandboxmc.build.tools.impl.tinker.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.impl.tinker.TinkerTool;
import com.mythicmc.sandboxmc.build.tools.menus.CreativeToolMenu;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;

public class TinkerToolMenu extends CreativeToolMenu<TinkerTool> {
    public TinkerToolMenu(TinkerTool tool, ItemRef itemRef) {
        super(tool, itemRef);
        setBreadcrumbs(CreativeToolType.TINKER.getMaterial(),
                Strings.text("build.tools.impl.tinker.menu.tinker-tool-menu.breadcrumb.title"),
                Strings.text("build.tools.impl.tinker.menu.tinker-tool-menu.breadcrumb.subtitle"));
    }

    @Override
    protected void registerButtons() {
        reg(size.middleCenter(), new TinkerBlockFromNowhere(this));

    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
