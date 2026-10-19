package com.mythicmc.sandboxmc.input;

import com.mythicmc.sandboxmc.moderation.TextFilter;
import com.mythicmc.sandboxmc.core.text.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.event.inventory.InventoryCloseEvent;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.event.player.PlayerAnvilInputEvent;
import net.minestom.server.inventory.type.AnvilInventory;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Reusable anvil text input: a real {@link AnvilInventory} with a paper in the input slot; typed text is mirrored onto the output paper, and clicking the output (cancelled, so nothing is taken) hands the text to the callback and closes. Paper names stay raw plain text so colour codes remain editable.
 *
 * @deprecated Use {@link com.mythicmc.sandboxmc.sign.SignInput} for short, GUI-flow input (it
 * stays in the menu flow and pre-fills cleanly) or {@link com.mythicmc.sandboxmc.chat.ChatInput}
 * for long or cancellable text. The anvil box caps at ~50 chars, lends/returns XP levels, and is
 * fiddlier than either; nothing in the sandbox should open a new anvil input. Kept only so any
 * straggler call still compiles.
 */
@Deprecated
public final class AnvilInput {

    private static final int INPUT_SLOT = 0;
    private static final int OUTPUT_SLOT = 2;

    // latest[0] is the live text (confirm reads it); originalLevel is the XP level before we lent levels.
    private record Pending(AnvilInventory inventory, Consumer<String> callback, String[] latest, int originalLevel) {
    }

    // Levels lent while the anvil is open: the client greys out the result unless the player can afford the 1-level rename; 40 avoids "Too Expensive!".
    private static final int LENT_LEVELS = 40;

    private static final Map<UUID, Pending> PENDING = new ConcurrentHashMap<>();

    public static void register() {
        var events = MinecraftServer.getGlobalEventHandler();

        events.addListener(PlayerAnvilInputEvent.class, event -> {
            Pending pending = PENDING.get(event.getPlayer().getUuid());
            if (pending == null || event.getInventory() != pending.inventory()) {
                return;
            }
            String text = event.getInput() == null ? "" : event.getInput();
            pending.latest()[0] = text;
            pending.inventory().setItemStack(OUTPUT_SLOT, paper(text.isEmpty() ? " " : text));
        });

        // Clicking the output paper confirms; cancel so nothing is ever pulled out.
        events.addListener(InventoryPreClickEvent.class, event -> {
            Pending pending = PENDING.get(event.getPlayer().getUuid());
            if (pending == null || event.getInventory() != pending.inventory()) {
                return;
            }
            event.setCancelled(true);
            if (event.getSlot() != OUTPUT_SLOT) {
                return;
            }
            String text = pending.latest()[0];
            if (text == null || text.isBlank()) {
                return;
            }
            if (TextFilter.rejectIfBlocked(event.getPlayer(), text)) {
                return;
            }
            PENDING.remove(event.getPlayer().getUuid());
            Player player = event.getPlayer();
            player.setLevel(pending.originalLevel());
            // Next tick: clear of the closing inventory before the callback opens another.
            player.scheduler().scheduleNextTick(() -> {
                player.closeInventory();
                pending.callback().accept(text.trim());
            });
        });

        // Clear only when the anvil itself closes: opening it closes a prior menu whose close event would wipe the pending we just registered.
        events.addListener(InventoryCloseEvent.class, event -> {
            Pending pending = PENDING.get(event.getPlayer().getUuid());
            if (pending != null && event.getInventory() == pending.inventory()) {
                event.getPlayer().setLevel(pending.originalLevel());
                PENDING.remove(event.getPlayer().getUuid());
            }
        });
    }

    public static void open(Player player, String title, Consumer<String> onComplete) {
        open(player, title, "", onComplete);
    }

    public static void open(Player player, String title, String initial, Consumer<String> onComplete) {
        AnvilInventory inventory = new AnvilInventory(Text.color(title));
        inventory.setRepairCost((short) 0);
        String seed = (initial == null || initial.isEmpty()) ? " " : initial;
        inventory.setItemStack(INPUT_SLOT, paper(seed));
        inventory.setItemStack(OUTPUT_SLOT, paper(seed));
        String[] latest = {initial == null ? "" : initial};
        // Lend levels so the result is clickable even at 0 XP; restored on close/confirm.
        int originalLevel = player.getLevel();
        player.setLevel(LENT_LEVELS);
        PENDING.put(player.getUuid(), new Pending(inventory, onComplete, latest, originalLevel));
        player.openInventory(inventory);
    }

    private static ItemStack paper(String raw) {
        return ItemStack.builder(Material.PAPER)
                .customName(Component.text(raw).decoration(TextDecoration.ITALIC, false))
                .build();
    }

    private AnvilInput() {
    }
}
