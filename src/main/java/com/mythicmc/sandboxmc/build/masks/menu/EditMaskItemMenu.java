package com.mythicmc.sandboxmc.build.masks.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.masks.MaskItem;
import com.mythicmc.sandboxmc.build.masks.MaskWithData;
import com.mythicmc.sandboxmc.build.masks.menu.add.AddMaskToItemMenu;
import com.mythicmc.sandboxmc.build.masks.menu.common.ToggleUnionButton;
import com.mythicmc.sandboxmc.build.masks.menu.material.MaskItemColorButton;
import com.mythicmc.sandboxmc.build.masks.menu.material.MaskItemTypeMenu;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import org.jetbrains.annotations.Nullable;

import java.util.List;


public class EditMaskItemMenu extends ChestMenu {
    private final BuildPlayer player;
    private final MaskItem maskItem;
    private final ItemRef itemRef;

    public EditMaskItemMenu(BuildPlayer player, MaskItem maskItem, ItemRef itemRef) {
        super(maskItem.getMasks().size() > 1 ? Strings.text("build.masks.menu.edit-mask-item-menu.title.multi") : Strings.text("build.masks.menu.edit-mask-item-menu.title.single"));
        this.player = player;
        this.maskItem = maskItem;
        this.itemRef = itemRef;
    }

    public BuildPlayer getPlayer() {
        return player;
    }

    public MaskItem getMaskItem() {
        return maskItem;
    }

    public ItemRef getItemRef() {
        return itemRef;
    }

    public <Data> void updateMaskAndDisplay(BuildPlayer player, MaskWithData<Data> mask) {
        MaskItem edited = maskItem.withEditedMask(mask);
        ItemStack stack = edited.renderItem();
        boolean updated = itemRef.setIfDidntChange(stack);
        if (!updated) {
            player.closeInventory();
            return;
        }

        EditMaskItemMenu editedMenu = new EditMaskItemMenu(player, edited, itemRef);
        ChestMenu maskMenu = mask.type().createMaskMenu(editedMenu, mask);
        if (maskItem.getMasks().size() == 1 || maskMenu == null) {
            editedMenu.display(player.getPlayer());
        } else {
            maskMenu.display(player.getPlayer());
        }
    }

    public void updateMaskAndDisplay(BuildPlayer player, MaskItem edited) {
        ItemStack stack = edited.renderItem();
        boolean updated = itemRef.setIfDidntChange(stack);
        if (!updated) {
            player.closeInventory();
            return;
        }

        EditMaskItemMenu editedMenu = new EditMaskItemMenu(player, edited, itemRef);
        editedMenu.display(player.getPlayer());
    }

    @Override
    protected void registerButtons() {
        List<MaskWithData<?>> masks = maskItem.getMasks();
        if (masks.isEmpty()) {
            reg(size.middleCenter(), MenuStack.of(Material.RED_BANNER)
                    .name(MiniText.mm(Strings.text("build.masks.menu.edit-mask-item-menu.no-masks.name")))
                    .lore(MiniText.wrap(Strings.text("build.masks.menu.edit-mask-item-menu.no-masks.lore")))
                    .buildButton());
            return;
        }

        if (masks.size() == 1) {
            reg(size.middleCenter(), MenuStack.of(Material.RED_BANNER)
                    .name(MiniText.mm(Strings.text("build.masks.menu.edit-mask-item-menu.no-mask-menu.name")))
                    .lore(MiniText.wrap(Strings.text("build.masks.menu.edit-mask-item-menu.no-mask-menu.lore")))
                    .buildButton());
            return;
        }

        int slot = 11;
        for (int i = 0; i < masks.size(); ++i) {
            MaskWithData mask = masks.get(i);
            ChestMenu menu = mask.type().createMaskMenu(this, mask);
            reg(slot, menu);
            ++slot;
        }
        if (masks.size() < MaskItem.MASKS_LIMIT) {
            reg(slot, new AddMaskToItemMenu(this, null));
        }

        reg(31, new ToggleUnionButton(this));
        reg(size.last(), new MaskItemTypeMenu(this));
        reg(size.last() - 1, new MaskItemColorButton(this));
    }

    @Override
    public @Nullable ChestMenu getRedirectOnDisplay(Player player) {
        if (maskItem.getMasks().size() == 1) {
            MaskWithData mask = maskItem.getMasks().getFirst();
            return mask.type().createMaskMenu(this, mask);
        }
        return null;
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
