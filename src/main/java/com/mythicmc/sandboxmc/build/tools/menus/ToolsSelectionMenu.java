package com.mythicmc.sandboxmc.build.tools.menus;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.builtin.GoBackButton;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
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

public final class ToolsSelectionMenu extends ChestMenu {
    public static final String ICON = "\uD83D\uDD27";

    private final ChestMenu parent;
    private final ToolsListener tools;

    public ToolsSelectionMenu(ChestMenu parent, ToolsListener tools) {
        super(ICON + Strings.text("build.tools.menus.tools-selection-menu.title"));
        this.parent = parent;
        this.tools = tools;
    }

    @Override
    protected void registerButtons() {
        List<CreativeTool<?, ?>> toolsList = new ArrayList<>(tools.getAll());
        toolsList.sort(Comparator.comparingInt(tool -> tool.getType().ordinal()));

        ChestLayouts.INSIDE.distribute(toolsList, (slot, tool) -> reg(slot, new ToolPickupButton(tool)));

        reg().bottomCenter(new GoBackButton(parent));
        reg(size().last(), new ToolSelectionCommandsButton());
    }

    @Override
    public ItemStack renderButton(Player player) {
        return new ItemBuilder2(Material.CHEST)
                .name("<green>" + ICON + Strings.text("build.tools.menus.tools-selection-menu.name"))
                .lore(List.of(
                        MiniText.mm("<cmd>tools"),
                        Component.empty(),
                        MiniText.mm(Strings.text("build.tools.menus.tools-selection-menu.lore.description")),
                        Component.empty(),
                        MiniText.mm(Strings.text("build.tools.menus.tools-selection-menu.lore.click"))
                ))
                .build();
    }

    private record ToolPickupButton(CreativeTool<?, ?> tool) implements com.mythicmc.sandboxmc.core.gui.ChestButton {
        @Override
        public void clickButton(Player player, com.mythicmc.sandboxmc.core.gui.ButtonClick click) {
            tool.giveToPlayer(BuildPlayer.of(player));
        }

        @Override
        public ItemStack renderButton(Player player) {
            var buildPlayer = BuildPlayer.of(player);
            var toolType = tool.getType();
            List<Component> lore = new ArrayList<>();
            lore.add(MiniText.mm("<dark_gray>/t " + toolType.getDbKey()));
            lore.add(toolType.getCategory().getLoreLine());
            lore.add(Component.empty());
            writeToolUsage(lore, buildPlayer);
            lore.add(Component.empty());
            lore.add(MiniText.mm(Strings.text("build.tools.menus.tools-selection-menu.pickup.lore.click")));

            return new ItemBuilder2(toolType.getMaterial())
                    .hideFlags()
                    .name(toolType.getDisplayName())
                    .lore(lore)
                    .build();
        }

        @SuppressWarnings({"rawtypes", "unchecked"})
        private void writeToolUsage(List<Component> lore, BuildPlayer buildPlayer) {
            CreativeTool rawTool = tool;
            rawTool.writeUsage(lore, rawTool.createDefaultItemBound(), rawTool.getPlayerBound(buildPlayer));
        }
    }

    private static final class ToolSelectionCommandsButton implements com.mythicmc.sandboxmc.core.gui.ChestButton {
        @Override
        public void clickButton(Player player, com.mythicmc.sandboxmc.core.gui.ButtonClick click) {
        }

        @Override
        public ItemStack renderButton(Player player) {
            return new ItemBuilder2(Material.COMMAND_BLOCK)
                    .name("<#BA00BA>\ud83d\uddae" + Strings.text("build.tools.menus.tools-selection-menu.commands.name"))
                    .lore(List.of(
                            MiniText.mm(Strings.text("build.tools.menus.tools-selection-menu.commands.lore.header")),
                            Component.empty(),
                            MiniText.mm(Strings.text("build.tools.menus.tools-selection-menu.commands.lore.description")),
                            Component.empty(),
                            MiniText.mm("<dark_gray>\ud83d\uddae <green>//fill dirt<gray>"),
                            MiniText.mm(Strings.text("build.tools.menus.tools-selection-menu.commands.lore.example1")),
                            Component.empty(),
                            MiniText.mm("<dark_gray>\ud83d\uddae <green>/fill block dirt"),
                            MiniText.mm(Strings.text("build.tools.menus.tools-selection-menu.commands.lore.example2"))
                    ))
                    .build();
        }
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
