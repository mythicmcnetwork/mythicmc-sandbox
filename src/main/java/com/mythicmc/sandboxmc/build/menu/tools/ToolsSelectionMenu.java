package com.mythicmc.sandboxmc.build.menu.tools;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.commands.tools.ToolCommand;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.ToolsListener;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;


public class ToolsSelectionMenu extends ChestMenu {
    public static final String ICON = "\uD83D\uDD27"; // 🔧

    private final BuildPlayer player;
    private final ChestMenu parent;
    private final ToolsListener tools;
    private final MenuList<CreativeTool<?, ?>> list;

    public ToolsSelectionMenu(BuildPlayer player, ChestMenu parent, ToolsListener tools) {
        super((String.valueOf(ICON) + Strings.text("build.menu.tools.tools-selection-menu.title")));
        this.player = player;
        this.parent = parent;
        this.tools = tools;
        this.list = new MenuList<>(this, ChestLayouts.INSIDE, ToolPickupButton::new);
        setTitleFunction(p -> list.titleWithPages(MiniText.mm(ICON + Strings.text("build.menu.tools.tools-selection-menu.title"))));
    }

    @Override
    protected void registerButtons() {
        List<CreativeTool<?, ?>> toolsList = new ArrayList<>(availableTools().toList());
        toolsList.sort(Comparator.comparingInt(t -> t.getType().ordinal()));

        // Pages fill the inside; the bottom corners stay free for the page arrows.
        list.distribute(toolsList, this::reg);

        reg().goBack(parent);
        reg(size.bottomCenter() + 1, new ToolSelectionCommandsButton());
    }

    private Stream<CreativeTool<?, ?>> availableTools() {
        if (!player.canEditWorld()) {
            return tools.getAll().stream()
                    .filter(tool -> tool.getType().isAvailableWithoutBuildPerms());

        }
        return tools.getAll().stream();
    }

    @Override
    public ItemStack renderButton(Player p) {
        BuildPlayer player = BuildPlayer.of(p);
        Component name = MiniText.mm("<green>" + String.valueOf(ICON) + Strings.text("build.menu.tools.tools-selection-menu.button.title"));

        List<Component> lore = new ArrayList<>();
        lore.add(MiniText.mm("<cmd>" + String.valueOf(ToolCommand.TOOLS_ALT)));
        lore.add(Component.empty());

        if (player.canEditWorld()) {
            lore.addAll(MiniText.wrap(Strings.text("build.menu.tools.tools-selection-menu.lore.can-edit")));
        } else {
            lore.addAll(MiniText.wrap(Strings.text("build.menu.tools.tools-selection-menu.lore.cannot-edit")));
        }
        lore.add(Component.empty());

        lore.add(MiniText.mm(Strings.text("build.menu.tools.tools-selection-menu.lore.click")));

        return MenuStack.of(Material.CHEST)
                .name(name)
                .lore(lore)
                .build();
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
