package com.mythicmc.sandboxmc.build.menu.enderchest.item;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.menu.enderchest.EnderChestMenu;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.storage.enderchest.EnderChestItem;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;

public class EnderChestItemMenu extends ChestMenu {
    private final EnderChestMenu parent;
    private final EnderChestItem item;

    public EnderChestItemMenu(EnderChestMenu parent, EnderChestItem item) {
        super(Strings.text("build.menu.enderchest.item.ender-chest-item-menu.title"), ChestSize.FOUR);
        this.parent = parent;
        this.item = item;
    }

    @Override
    protected void registerButtons() {
        reg(11, new GrabEnderChestItemButton(item));
        reg(15, new DeleteEnderChestItemButton(item));
        reg().goBack(parent);
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        if (click.isRightClick()) {
            super.clickButton(p, click);
            return;
        }

        BuildPlayer player = BuildPlayer.of(p);
        GrabEnderChestItemButton.copyToInventory(player, item);
    }

    @Override
    public ItemStack renderButton(Player player) {
        Lore lore = new Lore();
        lore.add(Strings.text("build.menu.enderchest.item.ender-chest-item-menu.lore.right-click"));
        lore.add(Strings.text("build.menu.enderchest.item.ender-chest-item-menu.lore.left-click"));

        return MenuStack.extraLore(item.getItemStack(), lore).build();
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
