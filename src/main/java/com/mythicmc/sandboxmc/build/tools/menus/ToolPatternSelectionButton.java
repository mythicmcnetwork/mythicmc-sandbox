package com.mythicmc.sandboxmc.build.tools.menus;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.menu.patterns.PatternSelectionMenu;
import com.mythicmc.sandboxmc.build.menu.patterns.use.ChoosePatternMenu;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.blocks.PatternBlock;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.data.ItemBoundPattern;
import com.mythicmc.sandboxmc.build.tools.impl.tinker.TinkeredBlock;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.instance.block.Block;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.Nullable;

// Hook up clickPlayerInventory in the owning menu's handleClickPlayerInventoryWhileOpen when using this.
public class ToolPatternSelectionButton implements ChestButton {
    private final ChestMenu menu;
    private final int slot;

    protected final CreativeTool<? extends ItemBoundPattern, ?> tool;
    protected final ItemRef itemRef;

    public ToolPatternSelectionButton(CreativeToolMenu<? extends CreativeTool<? extends ItemBoundPattern, ?>> menu, int slot) {
        this(menu, slot, menu.getTool(), menu.getItemRef());
    }

    public ToolPatternSelectionButton(ChestMenu menu, int slot, CreativeTool<? extends ItemBoundPattern, ?> tool, ItemRef itemRef) {
        this.menu = menu;
        this.slot = slot;
        this.tool = tool;
        this.itemRef = itemRef;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);
        ItemBoundPattern itemBound = tool.getItemBound(itemRef);
        CreativePattern existingPattern = itemBound.getPattern();

        if (click.isRightClick()) {
            if (existingPattern == null || existingPattern instanceof SingleBlockPattern || !existingPattern.hasEditMenu()) {
                new ChoosePatternMenu(menu, this::onPickPattern).display(player.getPlayer());
            } else {
                ChestMenu editMenu = existingPattern.getType().createEditMenu(menu, existingPattern, this::onPickPattern);
                if (editMenu != null) {
                    editMenu.display(player.getPlayer());
                }
            }
        } else {
            new PatternSelectionMenu(menu, this::onPickPattern)
                    .editing(existingPattern)
                    .display(player.getPlayer());
        }
    }

    private void onPickPattern(BuildPlayer player, CreativePattern pattern) {
        tool.editItemBound(player, itemRef, itemBound -> ((ItemBoundPattern) itemBound).setPattern(pattern));

        menu.reload().display(player.getPlayer());

        if (pattern instanceof SingleBlockPattern single) {
            ToolDataType.ITEM_BOUND.sendMsg(player, MiniText.mm(Strings.text("build.tools.menus.tool-pattern-selection-button.msg.set-block", "name", TinkeredBlock.getNameMM(single.getBlock()))));
        } else {
            ToolDataType.ITEM_BOUND.sendMsg(player, MiniText.mm(Strings.text("build.tools.menus.tool-pattern-selection-button.msg.set-pattern", "pattern", pattern.labelMM())));
        }
        player.playSound(SoundEvent.ENTITY_AXOLOTL_SPLASH, 2.0, 0.7);
    }

    public void clickPlayerInventory(InventoryPreClickEvent event) {
        event.setCancelled(true);
        if (event.getClick() instanceof Click.HotbarSwap || event.getClick() instanceof Click.OffhandSwap) {
            return;
        }

        clickPlayerInventory(event.getPlayer(), event.getClickedItem());
    }

    public void clickPlayerInventory(Player p, ItemStack clickedItem) {
        BuildPlayer player = BuildPlayer.of(p);
        if (clickedItem.material() == Material.AIR) {
            return;
        }

        CreativePattern pattern = getPattern(clickedItem);
        if (pattern == null) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.tools.menus.tool-pattern-selection-button.msg.title.invalid"),
                    MiniText.mm(Strings.text("build.tools.menus.tool-pattern-selection-button.msg.invalid")));
            player.playSound(SoundEvent.ENTITY_OCELOT_HURT, 1.7, 0.6);
            return;
        }

        boolean edited = tool.editItemBound(player, itemRef, itemBound -> ((ItemBoundPattern) itemBound).setPattern(pattern));
        if (edited) {
            if (pattern instanceof SingleBlockPattern) {
                ToolDataType.ITEM_BOUND.sendMsg(player, MiniText.mm(Strings.text("build.tools.menus.tool-pattern-selection-button.msg.updated-block", "pattern", pattern.labelMM())));
            } else {
                ToolDataType.ITEM_BOUND.sendMsg(player, MiniText.mm(Strings.text("build.tools.menus.tool-pattern-selection-button.msg.updated-pattern", "pattern", pattern.labelMM())));
            }
            player.playSound(SoundEvent.ENTITY_AXOLOTL_SPLASH, 2.0, 0.7);
        }

        ChestMenuInv.rerenderButton(slot, p);
    }

    @Nullable
    private CreativePattern getPattern(ItemStack clickedItem) {
        TinkeredBlock tinkered = TinkeredBlock.get(clickedItem);
        if (tinkered != null) {
            return new SingleBlockPattern(tinkered.block());
        }

        PatternBlock patternBlock = PatternBlock.get(clickedItem);
        if (patternBlock != null) {
            return patternBlock.pattern();
        }

        Block block = Block.fromKey(clickedItem.material().name());
        if (block == null || block.isAir()) {
            return null;
        }
        return new SingleBlockPattern(block);
    }

    @Override
    public ItemStack renderButton(Player p) {
        ItemBoundPattern itemBound = tool.getItemBound(itemRef.getItem());
        CreativePattern pattern = itemBound.getPattern();

        Component title = MiniText.mm(Strings.text("build.tools.menus.tool-pattern-selection-button.title"));

        Lore lore = new Lore();
        lore.add(ToolDataType.ITEM_BOUND.getLoreSubtitle());

        if (pattern == null) {
            lore.wrap(Strings.text("build.tools.menus.tool-pattern-selection-button.lore.no-pattern"));
        } else {
            lore.add(MiniText.mm(Strings.text("build.tools.menus.tool-pattern-selection-button.lore.fill", "property", pattern.getType().getPropertyName())));
            lore.add(pattern.lore());
        }
        lore.addEmpty();
        lore.add(getCallToAction(pattern));

        return MenuStack.of(Material.BUCKET, title, lore);
    }

    protected Lore getCallToAction(CreativePattern pattern) {
        Lore lore = new Lore();
        if (pattern instanceof SingleBlockPattern || pattern == null || !pattern.hasEditMenu()) {
            lore.add(Strings.text("build.tools.menus.tool-pattern-selection-button.lore.click.pick"));
        } else {
            lore.add(Strings.text("build.tools.menus.tool-pattern-selection-button.lore.click.edit"));
        }
        lore.add(Strings.text("build.tools.menus.tool-pattern-selection-button.lore.click.menu"));
        return lore;
    }
}
