package com.mythicmc.sandboxmc.build.tools.menus;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.menus.toggles.ToolPreferenceToggleButton;
import com.mythicmc.sandboxmc.build.tools.menus.toggles.ToolSettingToggleButton;
import com.mythicmc.sandboxmc.build.tools.menus.toggles.ToolToggle;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;

public abstract class CreativeToolMenu<T extends CreativeTool> extends ChestMenu {
    protected final T tool;
    protected final ItemRef itemRef;

    public CreativeToolMenu(T tool, ItemRef itemRef) {
        this(tool, itemRef, tool.getType().getDisplayName());
    }

    public CreativeToolMenu(T tool, ItemRef itemRef, String name) {
        super(name);
        this.tool = tool;
        this.itemRef = itemRef;
    }

    public T getTool() {
        return tool;
    }

    public ItemRef getItemRef() {
        return itemRef;
    }

    @SuppressWarnings("unchecked")
    public void regPreferenceToggle(int slot, ToolToggle toggle) {
        reg(slot, new ToolPreferenceToggleButton<>(slot, tool, toggle));
    }

    @SuppressWarnings("unchecked")
    public void regSettingToggle(int slot, ToolToggle toggle) {
        reg(slot, new ToolSettingToggleButton<>(slot, tool, itemRef, toggle));
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
