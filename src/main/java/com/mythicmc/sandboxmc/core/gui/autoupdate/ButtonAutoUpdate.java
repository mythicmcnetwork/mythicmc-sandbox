package com.mythicmc.sandboxmc.core.gui.autoupdate;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.text.CoreStrings;

import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import net.minestom.server.entity.Player;
import net.minestom.server.inventory.AbstractInventory;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.item.ItemStack;
import net.minestom.server.timer.TaskSchedule;

import java.util.function.Supplier;


public class ButtonAutoUpdate implements Supplier<TaskSchedule> {
    private final ChestButton button;
    private final int slot;

    private final Player player;
    private final TaskSchedule period;

    public ButtonAutoUpdate(ChestButton button, int slot, Player player, TaskSchedule period) {
        this.button = button;
        this.slot = slot;
        this.player = player;
        this.period = period;
    }

    @Override
    public TaskSchedule get() {
        try {
            AbstractInventory inv = player.getOpenInventory();
            if (!(inv instanceof ChestMenuInv chestMenuInv)) {
                return TaskSchedule.stop();
            }
            ChestMenu menu = chestMenuInv.getMenu();

            ChestButton buttonInSlot = menu.getButton(slot);
            if (buttonInSlot != button) {
                return TaskSchedule.stop();
            }

            ItemStack renderedItem = menu.render(slot, buttonInSlot, player);
            chestMenuInv.setItemStack(slot, renderedItem);
        } catch (Throwable t) {
            player.sendMessage(MiniText.mm(CoreStrings.text(player, "gui.button-update-error")));
            player.closeInventory();
            return TaskSchedule.stop();
        }

        return period;
    }

    public static void start(Player player, ChestButton button, int slot) {
        start(player, button, slot, TaskSchedule.tick(20));
    }

    public static void start(Player player, ChestButton button, int slot, TaskSchedule period) {
        player.scheduler().scheduleTask(new ButtonAutoUpdate(button, slot, player, period), period);
    }
}
