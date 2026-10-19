package com.mythicmc.sandboxmc.build.tools.menus;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.build.mode.BuildMode;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.List;

public final class CreativeMainMenu extends ChestMenu {
    public static final String ICON = "\uD83C\uDF0C";

    public CreativeMainMenu() {
        super(ICON + Strings.text("build.tools.menus.creative-main-menu.title"));
    }

    @Override
    protected void registerButtons() {
        reg(10, new ToolsSelectionMenu(this, BuildMode.tools()));
        reg(12, new InfoButton(Material.COMPARATOR,
                Strings.text("build.tools.menus.creative-main-menu.info.masks.name"),
                Strings.text("build.tools.menus.creative-main-menu.info.masks.description")));
        reg(14, new InfoButton(Material.CRAFTING_TABLE,
                Strings.text("build.tools.menus.creative-main-menu.info.patterns.name"),
                Strings.text("build.tools.menus.creative-main-menu.info.patterns.description")));
        reg(16, new InfoButton(Material.ECHO_SHARD,
                Strings.text("build.tools.menus.creative-main-menu.info.history.name"),
                Strings.text("build.tools.menus.creative-main-menu.info.history.description")));

        reg(28, new InfoButton(Material.ENDER_CHEST,
                Strings.text("build.tools.menus.creative-main-menu.info.ender-chest.name"),
                Strings.text("build.tools.menus.creative-main-menu.info.ender-chest.description")));
        reg(30, new ClipboardButton());
        reg(32, new InfoButton(Material.COMMAND_BLOCK,
                Strings.text("build.tools.menus.creative-main-menu.info.world-admin.name"),
                Strings.text("build.tools.menus.creative-main-menu.info.world-admin.description")));
        reg(34, new InfoButton(Material.FURNACE,
                Strings.text("build.tools.menus.creative-main-menu.info.jobs.name"),
                Strings.text("build.tools.menus.creative-main-menu.info.jobs.description")));

        reg(45, new ClearInventoryButton());
        reg(size().last() - 2, new InfoButton(Material.REPEATER,
                Strings.text("build.tools.menus.creative-main-menu.info.preferences.name"),
                Strings.text("build.tools.menus.creative-main-menu.info.preferences.description")));
        reg(size().last() - 1, new InfoButton(Material.GRASS_BLOCK,
                Strings.text("build.tools.menus.creative-main-menu.info.worlds.name"),
                Strings.text("build.tools.menus.creative-main-menu.info.worlds.description")));
    }

    private record InfoButton(Material material, String name, String description) implements ChestButton {
        @Override
        public void clickButton(Player player, ButtonClick click) {
            player.sendMessage(MiniText.mm(Strings.text("build.tools.menus.creative-main-menu.info-button.msg.not-ported", "name", name)));
        }

        @Override
        public ItemStack renderButton(Player player) {
            return new ItemBuilder2(material)
                    .name("<green>" + name)
                    .lore(List.of(
                            MiniText.mm("<gray>" + description),
                            Component.empty(),
                            MiniText.mm(Strings.text("build.tools.menus.creative-main-menu.lore.click"))
                    ))
                    .build();
        }
    }

    private static final class ClipboardButton implements ChestButton {
        @Override
        public void clickButton(Player player, ButtonClick click) {
            boolean hasClipboard = com.mythicmc.sandboxmc.build.mode.BuildPlayer.of(player).getClipboard() != null;
            player.sendMessage(MiniText.mm(hasClipboard
                    ? Strings.text("build.tools.menus.creative-main-menu.clipboard.msg.loaded")
                    : Strings.text("build.tools.menus.creative-main-menu.clipboard.msg.empty")));
        }

        @Override
        public ItemStack renderButton(Player player) {
            return new ItemBuilder2(Material.CHEST)
                    .name(Strings.text("build.tools.menus.creative-main-menu.clipboard.name"))
                    .lore(List.of(
                            MiniText.mm(Strings.text("build.tools.menus.creative-main-menu.clipboard.lore.description")),
                            Component.empty(),
                            MiniText.mm(Strings.text("build.tools.menus.creative-main-menu.lore.click"))
                    ))
                    .build();
        }
    }

    private static final class ClearInventoryButton implements ChestButton {
        @Override
        public void clickButton(Player player, ButtonClick click) {
            player.getInventory().clear();
            player.sendMessage(MiniText.mm(Strings.text("build.tools.menus.creative-main-menu.clear-inventory.msg")));
        }

        @Override
        public ItemStack renderButton(Player player) {
            return new ItemBuilder2(Material.SCULK_SENSOR)
                    .name(Strings.text("build.tools.menus.creative-main-menu.clear-inventory.name"))
                    .lore(List.of(MiniText.mm(Strings.text("build.tools.menus.creative-main-menu.clear-inventory.lore.description"))))
                    .build();
        }
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
