package com.mythicmc.sandboxmc.build.tools.impl.move.menu;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.ItemBoundNumberButton;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.NumberInput;
import com.mythicmc.sandboxmc.build.tools.impl.move.MoveTool;
import com.mythicmc.sandboxmc.build.tools.menus.CreativeToolMenu;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;


public class MoveDistanceButton implements ChestButton {
    public static final NumberInput<MoveTool.Settings> DISTANCE_BLOCKS = NumberInput.consumerInt(
            Material.TRIDENT, NamedTextColor.AQUA,
            Strings.text("build.tools.impl.move.menu.move-distance-button.blocks.title"),
            MiniText.wrap(Strings.text("build.tools.impl.move.menu.move-distance-button.blocks.description")),
            1, 1, 180,
            s -> s.blocks, (s, value) -> s.blocks = value);

    public static final NumberInput<MoveTool.Settings> DISTANCE_MULTIPLES = NumberInput.consumerInt(
            Material.RAW_COPPER, NamedTextColor.GREEN,
            Strings.text("build.tools.impl.move.menu.move-distance-button.multiples.title"),
            MiniText.wrap(Strings.text("build.tools.impl.move.menu.move-distance-button.multiples.description")),
            1, 1, 32,
           s -> s.multiples, (s, value) -> s.multiples = value);

    private final int slot;
    private final CreativeToolMenu<MoveTool> menu;

    private final ItemBoundNumberButton<MoveTool.Settings> blocksButton;
    private final ItemBoundNumberButton<MoveTool.Settings> multiplesButton;

    public MoveDistanceButton(int slot, CreativeToolMenu<MoveTool> menu) {
        this.slot = slot;
        this.menu = menu;

        this.blocksButton = new ItemBoundNumberButton<>(slot, menu, DISTANCE_BLOCKS) {
            protected Lore createExtraLore(BuildPlayer player, double playerValue) {
                return new Lore().addEmpty().add(Strings.text("build.tools.impl.move.menu.move-distance-button.blocks.switch-hint"));
            }
            protected boolean canRightClickToReset() {
                return false;
            }
        };
        this.multiplesButton = new ItemBoundNumberButton<>(slot, menu, DISTANCE_MULTIPLES) {
            protected Lore createExtraLore(BuildPlayer player, double playerValue) {
                return new Lore().addEmpty().add(Strings.text("build.tools.impl.move.menu.move-distance-button.multiples.switch-hint"));
            }
            protected boolean canRightClickToReset() {
                return false;
            }
        };
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);

        MoveTool.Settings settings = menu.getTool().getItemBound(menu.getItemRef());
        if (click.isRightClick()) {
            settings.moveMultiples = !settings.moveMultiples;
            menu.getTool().editItemBound(player, menu.getItemRef(), s -> s.moveMultiples = settings.moveMultiples);

            player.playSound(SoundEvent.BLOCK_NETHER_WOOD_BUTTON_CLICK_ON, settings.moveMultiples ? 1.1 : 1.4);
            if (settings.moveMultiples) {
                ToolDataType.ITEM_BOUND.sendMsg(player, MiniText.mm(Strings.text("build.tools.impl.move.menu.move-distance-button.switched.multiples")));
            } else {
                ToolDataType.ITEM_BOUND.sendMsg(player, MiniText.mm(Strings.text("build.tools.impl.move.menu.move-distance-button.switched.blocks")));
            }
            ChestMenuInv.rerenderButton(slot, p);
            return;
        }

        if (settings.moveMultiples) {
            multiplesButton.clickButton(p, click);
        } else {
            blocksButton.clickButton(p, click);
        }
    }

    @Override
    public ItemStack renderButton(Player player) {
        MoveTool.Settings settings = menu.getTool().getItemBound(menu.getItemRef());
        if (settings.moveMultiples) {
            return multiplesButton.renderButton(player);
        } else {
            return blocksButton.renderButton(player);
        }
    }
}
