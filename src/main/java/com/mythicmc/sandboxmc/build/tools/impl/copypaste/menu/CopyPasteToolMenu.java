package com.mythicmc.sandboxmc.build.tools.impl.copypaste.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.build.storage.playerdata.clipboard.PlayerClipboard;
import com.mythicmc.sandboxmc.build.support.Axis;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.CopyPasteSettings;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.CopyPasteTool;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.menu.elems.ClipboardSlotButton;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.menu.elems.FlipClipButton;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.menu.elems.RotateClipButton;
import com.mythicmc.sandboxmc.build.tools.menus.*;
import com.mythicmc.sandboxmc.build.tools.menus.toggles.ToolSettingToggleButton;
import com.mythicmc.sandboxmc.build.tools.menus.toggles.ToolToggle;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;


public class CopyPasteToolMenu extends CreativeToolMenu<CopyPasteTool> {
    public static final ToolToggle<CopyPasteSettings> IGNORE_PASTING_AIR = new ToolToggle<>(
            Material.FEATHER, Strings.text("build.tools.impl.copypaste.menu.copy-paste-tool-menu.toggle.ignore-pasting-air.name"),
            MiniText.wrap(Strings.text("build.tools.impl.copypaste.menu.copy-paste-tool-menu.toggle.ignore-pasting-air.lore")),
            CopyPasteSettings::isIgnorePasteAir, CopyPasteSettings::setIgnorePasteAir);

    public static final ToolToggle<CopyPasteSettings> IGNORE_MASKS = new ToolToggle<>(
            Material.DRAGON_HEAD, Strings.text("build.tools.impl.copypaste.menu.copy-paste-tool-menu.toggle.ignore-masks.name"),
            MiniText.wrap(Strings.text("build.tools.impl.copypaste.menu.copy-paste-tool-menu.toggle.ignore-masks.lore")),
            CopyPasteSettings::isIgnoreMasks, CopyPasteSettings::setIgnoreMasks);

    public static final ToolToggle<CopyPasteSettings> TRANSFORM_PROPERTIES = new ToolToggle<>(
            Material.JIGSAW, Strings.text("build.tools.impl.copypaste.menu.copy-paste-tool-menu.toggle.transform-properties.name"),
            MiniText.wrap(Strings.text("build.tools.impl.copypaste.menu.copy-paste-tool-menu.toggle.transform-properties.lore")),
            CopyPasteSettings::isTransformingProperties, CopyPasteSettings::setTransformProperties);

    public CopyPasteToolMenu(CopyPasteTool tool, ItemRef itemRef) {
        super(tool, itemRef);
    }

    @Override
    protected void registerButtons() {
        for (int index = 0; index < PlayerClipboard.CLIPBOARD_ENTRIES; ++index) {
            int slot = 11 + index;
            reg(slot, new ClipboardSlotButton(index, slot));
        }

        reg(29, (java.util.function.Function<Integer, com.mythicmc.sandboxmc.core.gui.ChestButton>) slot -> new FlipClipButton(tool, itemRef, Axis.X, CopyPasteSettings::isFlipX, CopyPasteSettings::setFlipX, slot));
        reg(30, (java.util.function.Function<Integer, com.mythicmc.sandboxmc.core.gui.ChestButton>) slot -> new FlipClipButton(tool, itemRef, Axis.Z, CopyPasteSettings::isFlipZ, CopyPasteSettings::setFlipZ, slot));

        reg(38, new RotateClipButton(tool, itemRef, false));
        reg(39, new RotateClipButton(tool, itemRef, true));

        reg(32, (java.util.function.Function<Integer, com.mythicmc.sandboxmc.core.gui.ChestButton>) slot -> new ToolSettingToggleButton<>(slot, tool, itemRef, IGNORE_PASTING_AIR));
        reg(41, (java.util.function.Function<Integer, com.mythicmc.sandboxmc.core.gui.ChestButton>) slot -> new ToolSettingToggleButton<>(slot, tool, itemRef, TRANSFORM_PROPERTIES));
        reg(42, (java.util.function.Function<Integer, com.mythicmc.sandboxmc.core.gui.ChestButton>) slot -> new ToolSettingToggleButton<>(slot, tool, itemRef, IGNORE_MASKS));

    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
