package com.mythicmc.sandboxmc.build.menu.preferences.numberinput;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.menus.CreativeToolMenu;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.item.ItemStack;
import net.minestom.server.sound.SoundEvent;
import com.mythicmc.sandboxmc.text.Strings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class ItemBoundNumberButton<ItemBound> extends AbstractNumberInputButton<ItemBound> {
    private static final Logger LOG = LoggerFactory.getLogger(ItemBoundNumberButton.class);

    private final CreativeTool<ItemBound, ?> tool;
    private final ItemRef itemRef;

    private boolean closeOnSet = false;

    public ItemBoundNumberButton(int slot, CreativeTool<ItemBound, ?> tool, ItemRef itemRef, NumberInput<ItemBound> number) {
        super(slot, ToolDataType.ITEM_BOUND, number);
        this.tool = tool;
        this.itemRef = itemRef;
    }

    public ItemBoundNumberButton(int slot, CreativeToolMenu<? extends CreativeTool<ItemBound, ?>> toolMenu, NumberInput<ItemBound> number) {
        super(slot, ToolDataType.ITEM_BOUND, number);
        this.tool = toolMenu.getTool();
        this.itemRef = toolMenu.getItemRef();
    }

    public ItemBoundNumberButton<ItemBound> withCloseOnSet() {
        this.closeOnSet = true;
        return this;
    }

    @Override
    protected double getValue(BuildPlayer player) {
        ItemBound itemBound = tool.getItemBound(itemRef);
        return number.getValue().apply(itemBound);
    }

    public void setValue(BuildPlayer player, double value) {
        try {
            ItemBound itemBound = tool.getItemBound(itemRef);
            double before = number.getValue().apply(itemBound);
            number.editValue().apply(itemBound, value);
            ItemStack modifiedStack = tool.renderItem(itemBound, player);

            boolean changed = itemRef.setIfDidntChange(modifiedStack);
            if (!changed) {
                player.playSound(SoundEvent.ENTITY_ENDERMAN_TELEPORT, 0.6);
                player.sendPit(NamedTextColor.RED, Strings.text("build.menu.preferences.numberinput.item-bound-number-button.oops.title"),
                        MiniText.mm(Strings.text("build.menu.preferences.numberinput.item-bound-number-button.oops.message")));
                player.closeInventory();
                return;
            }

            String colorHex = number.textColor().asHexString();
            onSetValue(player, colorHex, before, value);
        } catch (Throwable t) {
            LOG.error("Error with input handling", t);
            player.sendPitError(MiniText.mm(Strings.text("build.menu.preferences.numberinput.item-bound-number-button.error-message")));
            player.closeInventory();
        }
    }

    public void onSetValue(BuildPlayer player, String colorHex, double before, double after) {
        player.playSound(SoundEvent.BLOCK_NOTE_BLOCK_BELL, 1.1, 0.7);
        player.sendPit(number.textColor(), number.name(), MiniText.mm(Strings.text("build.menu.preferences.numberinput.item-bound-number-button.adjusted-message",
                "before", formatValue(before), "color", colorHex, "after", formatValue(after))));
        if (closeOnSet) {
            player.closeInventory();
        }
    }
}
