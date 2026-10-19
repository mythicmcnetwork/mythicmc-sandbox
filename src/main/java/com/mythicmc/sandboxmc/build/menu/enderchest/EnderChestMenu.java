package com.mythicmc.sandboxmc.build.menu.enderchest;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.commands.enderchest.EnderChestCommand;
import com.mythicmc.sandboxmc.build.commands.enderchest.EnderChestSaveCommand;
import com.mythicmc.sandboxmc.build.menu.enderchest.item.EnderChestItemMenu;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.storage.enderchest.EnderChestItem;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;


public class EnderChestMenu extends ChestMenu {
    public static final String ICON = "\uD83D\uDCDA"; // 📚

    private final ChestMenu parent;
    private final BuildPlayer player;

    private final MenuList<EnderChestItem> menuList;

    public EnderChestMenu(ChestMenu parent, BuildPlayer player) {
        super(Strings.text("build.menu.enderchest.ender-chest-menu.title"));
        this.parent = parent;
        this.player = player;

        this.menuList = new MenuList<>(this, ChestLayouts.INSIDE, item -> new EnderChestItemMenu(this, item));
    }

    public BuildPlayer getPlayer() {
        return player;
    }

    @Override
    protected void registerButtons() {
        List<EnderChestItem> items = new ArrayList<>(player.getEnderChest().getItems());
        items.sort(Comparator.comparingLong(EnderChestItem::getCreationTimestamp));

        if (items.isEmpty()) {
            reg(size.middleCenter(), new EnderChestInfoButton(player));
        } else {
            menuList.distribute(items, this::reg);
            reg(size.bottomCenter() + 3, new EnderChestInfoButton(player));
        }

        reg().goBack(parent);
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.menu.enderchest.ender-chest-menu.button.title", "icon", ICON));

        Lore lore = new Lore();
        lore.add(MiniText.mm("<cmd>" + String.valueOf(EnderChestCommand.LABEL_SHORT)));
        lore.addEmpty();

        lore.wrap(Strings.text("build.menu.enderchest.ender-chest-menu.lore.description"));

        lore.addEmpty();
        lore.add(Strings.text("build.menu.enderchest.ender-chest-menu.lore.cta"));

        return MenuStack.of(Material.ENDER_CHEST, name, lore);
    }

    @Override
    public void handleClickPlayerInventoryWhileOpen(InventoryPreClickEvent event) {
        event.setCancelled(true);

        BuildPlayer player = BuildPlayer.of(event.getPlayer());

        ItemStack clickedItem = event.getClickedItem();
        if (clickedItem.isAir()) {
            player.playSound(SoundEvent.ENTITY_ARMADILLO_HURT, Pitch.rng(1.8, 0.2));
            return;
        }

        boolean saved = EnderChestSaveCommand.saveItem(player, clickedItem);
        if (saved) {
            reload().display(player.getPlayer());
        }
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
