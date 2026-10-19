package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.text.Text;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.sound.Sound;
import net.minestom.server.entity.Player;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.ItemStack;
import net.minestom.server.sound.SoundEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Control slots: Close = size-5, Back = size-6, Prev = size-9, Next = size-1.
 */
public abstract class Menu {

    private final Inventory inventory;
    private final Map<Integer, Consumer<Player>> handlers = new HashMap<>();
    private final Map<Integer, Consumer<Player>> rightHandlers = new HashMap<>();
    private final Map<Integer, Consumer<Player>> shiftLeftHandlers = new HashMap<>();
    private final Map<Integer, Consumer<Player>> shiftRightHandlers = new HashMap<>();
    // Fires on a genuine close (Esc), not when another menu opens over it; lets a chrome-less menu use Esc as back.
    private Consumer<Player> closeHandler;

    protected Menu(int rows, String title) {
        int clamped = Math.max(1, Math.min(6, rows));
        InventoryType type = switch (clamped) {
            case 1 -> InventoryType.CHEST_1_ROW;
            case 2 -> InventoryType.CHEST_2_ROW;
            case 3 -> InventoryType.CHEST_3_ROW;
            case 4 -> InventoryType.CHEST_4_ROW;
            case 5 -> InventoryType.CHEST_5_ROW;
            default -> InventoryType.CHEST_6_ROW;
        };
        this.inventory = new Inventory(type, Text.color(title));
    }

    public void setItem(int slot, ItemStack item) {
        setButton(slot, item, null);
    }

    public void setButton(int slot, ItemStack item, Consumer<Player> handler) {
        setButton(slot, item, handler, null);
    }

    public void setButton(int slot, ItemStack item, Consumer<Player> left, Consumer<Player> right) {
        setButton(slot, item, left, right, null, null);
    }

    public void setButton(int slot, ItemStack item, Consumer<Player> left, Consumer<Player> right,
                          Consumer<Player> shiftLeft, Consumer<Player> shiftRight) {
        if (slot < 0 || slot >= inventory.getSize()) return;
        inventory.setItemStack(slot, item);
        bind(handlers, slot, left);
        bind(rightHandlers, slot, right);
        bind(shiftLeftHandlers, slot, shiftLeft);
        bind(shiftRightHandlers, slot, shiftRight);
    }

    private static void bind(Map<Integer, Consumer<Player>> map, int slot, Consumer<Player> handler) {
        if (handler != null) {
            map.put(slot, handler);
        } else {
            map.remove(slot);
        }
    }

    public void setClose(ItemStack item, Consumer<Player> handler) {
        setButton(inventory.getSize() - 5, item, handler);
    }

    public void setBack(ItemStack item, Consumer<Player> handler) {
        setButton(inventory.getSize() - 6, item, handler);
    }

    public void setPrevPage(ItemStack item, Consumer<Player> handler) {
        setButton(inventory.getSize() - 9, item, handler);
    }

    public void setNextPage(ItemStack item, Consumer<Player> handler) {
        setButton(inventory.getSize() - 1, item, handler);
    }

    protected abstract MenuGate gate();

    /** Overrides must call {@code super.open(player)} or they skip the gate. */
    public void open(Player player) {
        if (!gate().allows(player)) {
            player.closeInventory();
            player.playSound(Sound.sound(SoundEvent.BLOCK_NOTE_BLOCK_BASS, Sound.Source.PLAYER, 0.5f, 0.7f));
            player.sendActionBar(Text.color(Strings.text("menu.menu.gate-denied")));
            return;
        }
        MenuManager.track(player, this);
        player.openInventory(inventory);
    }

    /** Runs on a genuine close (Esc), not when a sub-menu opens over this one. */
    public void onClose(Consumer<Player> handler) {
        this.closeHandler = handler;
    }

    Consumer<Player> closeHandler() {
        return closeHandler;
    }

    public Inventory getInventory() {
        return inventory;
    }

    public void handleClick(int slot, Player player, boolean rightClick, boolean shift) {
        if (shift) {
            Consumer<Player> shiftHandler = (rightClick ? shiftRightHandlers : shiftLeftHandlers).get(slot);
            if (shiftHandler != null) {
                shiftHandler.accept(player);
                return;
            }
        }
        if (rightClick) {
            Consumer<Player> right = rightHandlers.get(slot);
            if (right != null) {
                right.accept(player);
                return;
            }
        }
        Consumer<Player> handler = handlers.get(slot);
        if (handler != null) handler.accept(player);
    }
}
