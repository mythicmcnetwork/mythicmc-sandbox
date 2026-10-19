package com.mythicmc.sandboxmc.build.menu;

import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.build.events.EventHandler;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.masks.MaskItem;
import com.mythicmc.sandboxmc.build.patterns.blocks.PatternBlock;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.ToolsListener;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import net.minestom.server.entity.Player;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.event.player.PlayerSwapItemEvent;
import net.minestom.server.inventory.AbstractInventory;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SwapListener {
    private static final Logger LOG = LoggerFactory.getLogger(SwapListener.class);

    private final ToolsListener tools;

    public SwapListener(ToolsListener tools) {
        this.tools = tools;
    }

    @EventHandler
    public void onSwapOutsideMenu(PlayerSwapItemEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getOffHandItem();

        // Only a tool, mask or pattern block opens a menu; anything else swaps hands as usual.
        if (openItemMenu(player, item, ItemRef.mainHand(player))) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = false)
    public void onSwapInsideMenu(InventoryPreClickEvent event) {
        BuildPlayer player = BuildPlayer.of(event.getPlayer());
        AbstractInventory openInv = player.getPlayer().getOpenInventory();
        if (!(openInv instanceof ChestMenuInv)) {
            return;
        }

        AbstractInventory clickedInv = event.getInventory();
        if (clickedInv != player.getInventory()) {
            return;
        }

        if (! (event.getClick() instanceof Click.OffhandSwap)) {
            return;
        }

        event.setCancelled(true);
        ItemRef itemRef = ItemRef.slot(player, event.getSlot());
        openItemMenu(player.getPlayer(), event.getClickedItem(), itemRef);
    }

    private boolean openItemMenu(Player p, ItemStack item, ItemRef itemRef) {
        BuildPlayer player = BuildPlayer.of(p);

        MaskItem maskItem = MaskItem.get(item);
        if (maskItem != null) {
            maskItem.openEditMenu(player, itemRef);
            return true;
        }

        PatternBlock patternBlock = PatternBlock.get(item);
        if (patternBlock != null) {
            ChestMenu editMenu = patternBlock.createEditMenu(null, itemRef);
            if (editMenu != null) {
                editMenu.display(player.getPlayer());
                return true;
            }
        }

        CreativeTool tool = tools.get(item);
        if (tool == null) {
            return false;
        }

        tool.openSettingsMenu(player, itemRef);
        return true;
    }

    @EventHandler
    public void openMenuOnSwap(InventoryPreClickEvent event) {
        BuildPlayer player = BuildPlayer.of(event.getPlayer());
        AbstractInventory clickedInv = event.getInventory();
        if (!(clickedInv instanceof ChestMenuInv menuInv)) {
            return;
        }

        if (event.getClick() instanceof Click.HotbarSwap) {
            event.setCancelled(true);
            if (menuInv.getMenu() instanceof CreativeMainMenu) {
                player.closeInventory();
            } else {
                new CreativeMainMenu(player).display(player.getPlayer());
            }
        }
    }
}
