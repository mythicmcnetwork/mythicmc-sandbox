package com.mythicmc.sandboxmc.build.masks.menu.editmask.block;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.support.BlockFmt;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.masks.MaskWithData;
import com.mythicmc.sandboxmc.build.masks.menu.EditMaskItemMenu;
import com.mythicmc.sandboxmc.build.masks.menu.editmask.EditMaskMenu;
import com.mythicmc.sandboxmc.build.menu.patterns.BlockSelectionMenu;
import com.mythicmc.sandboxmc.build.tools.impl.tinker.TinkeredBlock;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.instance.block.Block;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;


public class PickMaskBlockTypeButton implements ChestButton {
    private final EditMaskItemMenu menu;
    private final EditMaskMenu<? extends MaskWithBlock> parent;
    private final boolean showTinker;

    public PickMaskBlockTypeButton(EditMaskItemMenu menu, EditMaskMenu<? extends MaskWithBlock> parent, boolean showTinker) {
        this.menu = menu;
        this.parent = parent;
        this.showTinker = showTinker;
    }

    @Override
    public void clickButton(Player player, ButtonClick click) {
        new BlockSelectionMenu(parent, this::onPickBlock).display(player);
    }

    public void onPickBlock(BuildPlayer player, Block block) {
        MaskWithData<? extends MaskWithBlock> mask = parent.getMask();
        mask.data().setBlock(block);
        menu.updateMaskAndDisplay(player, mask);

        ToolDataType.MASK_BOUND.sendPit(player, MiniText.mm(Strings.text("build.masks.menu.editmask.block.pick-mask-block-type-button.set", "block", BlockFmt.getName(block))));
        player.playSound(SoundEvent.ENTITY_AXOLOTL_SPLASH, 2, 0.7);
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.masks.menu.editmask.block.pick-mask-block-type-button.name"));

        Lore lore = new Lore();
        lore.add(ToolDataType.MASK_BOUND.getLoreSubtitle());
        lore.addEmpty();
        lore.wrap(Strings.text("build.masks.menu.editmask.block.pick-mask-block-type-button.description"));
        lore.addEmpty();

        MaskWithBlock data = parent.getData();
        if (showTinker) {
            TinkeredBlock tinkered = new TinkeredBlock(data.getBlock(), true);
            lore.add(MiniText.mm(Strings.text("build.masks.menu.editmask.block.pick-mask-block-type-button.block-tinkered", "block", tinkered.getNameMM())));
            lore.add(tinkered.propertiesLore());
        } else {
            lore.add(MiniText.mm(Strings.text("build.masks.menu.editmask.block.pick-mask-block-type-button.block-plain", "block", BlockFmt.getName(data.getBlock()))));
        }

        lore.addEmpty();
        lore.add(Strings.text("build.masks.menu.editmask.block.pick-mask-block-type-button.cta"));

        Material material = data.getBlock().registry().material();
        material = material == null ? Material.BUCKET : material;

        return MenuStack.of(material, name, lore);
    }

    public void clickPlayerInventory(InventoryPreClickEvent event) {
        event.setCancelled(true);
        if (event.getClick() instanceof Click.HotbarSwap) {
            return;
        }

        BuildPlayer player = BuildPlayer.of(event.getPlayer());
        ItemStack clickedItem = event.getClickedItem();

        Block block = Block.fromKey(clickedItem.material().name());
        if (block == null || block.isAir()) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.masks.menu.editmask.block.pick-mask-block-type-button.invalid.title"), MiniText.mm(Strings.text("build.masks.menu.editmask.block.pick-mask-block-type-button.invalid.message")));
            player.playSound(SoundEvent.ENTITY_OCELOT_HURT, 1.7, 0.6);
            return;
        }

        onPickBlock(player, block);
    }
}
