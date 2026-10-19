package com.mythicmc.sandboxmc.build.tools.impl.replace.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.build.tools.impl.replace.ReplaceTool;
import com.mythicmc.sandboxmc.build.tools.impl.replace.replacementconfig.ReplacementConfig;
import com.mythicmc.sandboxmc.build.tools.impl.replace.replacementconfig.ReplacementEntry;
import com.mythicmc.sandboxmc.build.tools.menus.CreativeToolMenu;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;

import java.util.ArrayList;
import java.util.List;

public class ReplaceToolMenu extends CreativeToolMenu<ReplaceTool> {
    public ReplaceToolMenu(ReplaceTool tool, ItemRef itemRef) {
        super(tool, itemRef);
        tool.getItemBound(itemRef);
        setBreadcrumbs(tool.getType().getMaterial(), Strings.text("build.tools.impl.replace.menu.replace-tool-menu.breadcrumb-title"), Strings.text("build.tools.impl.replace.menu.replace-tool-menu.breadcrumb-action"));
    }

    public ReplacementConfig getReplacementConfig() {
        return tool.loadReplacementsSafe(itemRef);
    }

    @Override
    protected void registerButtons() {
        ReplacementConfig replacementConfig = getReplacementConfig();
        List<ReplacementEntry> entries = replacementConfig.getAsList();

        List<ChestButton> buttons = new ArrayList<>();
        entries.forEach(entry -> {
            buttons.add(new ReplacementEntryMenu(this, entry));
        });

        if (entries.size() < ReplacementConfig.MAX_ENTRIES) {
            buttons.add(new ReplacementEntryMenu(this, null));
        }

        ChestLayouts.INSIDE.distribute(buttons, this::reg);

    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
