package com.mythicmc.sandboxmc.build.menu.clipboard;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.commands.tools.ClipboardCommand;
import com.mythicmc.sandboxmc.build.menu.tools.ToolPickupButton;
import com.mythicmc.sandboxmc.build.storage.playerdata.clipboard.PlayerClipboard;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.ToolsListener;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.CopyPasteTool;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.menu.elems.ClipboardSlotButton;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;


public class ClipboardMenu extends ChestMenu {
    public static final String ICON = "\uD83D\uDCCB"; // 📋

    private final ChestMenu parent;
    private final ToolsListener tools;

    public ClipboardMenu(ChestMenu parent, ToolsListener tools) {
        super(Strings.text("build.menu.clipboard.clipboard-menu.title"));
        this.parent = parent;
        this.tools = tools;
    }

    @Override
    protected void registerButtons() {
        for (int index = 0; index < PlayerClipboard.CLIPBOARD_ENTRIES; ++index) {
            int slot = 20 + index;
            reg(slot, new ClipboardSlotButton(index, slot));
        }

        reg().goBack(parent);

        CopyPasteTool copyPasteTool = (CopyPasteTool) tools.get(CreativeToolType.COPY_PASTE);
        reg(size.bottomCenter() + 1, new ToolPickupButton(copyPasteTool));
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.menu.clipboard.clipboard-menu.button.title", "icon", ICON));

        Lore lore = new Lore();
        lore.add(MiniText.mm("<cmd>" + String.valueOf(ClipboardCommand.LABEL)));
        lore.addEmpty();
        lore.wrap(Strings.text("build.menu.clipboard.clipboard-menu.lore.description"));
        lore.addEmpty();
        lore.add(Strings.text("build.menu.clipboard.clipboard-menu.lore.cta"));

        return MenuStack.of(Material.HEAVY_CORE, name, lore);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
