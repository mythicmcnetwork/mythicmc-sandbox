package com.mythicmc.sandboxmc.chat;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.moderation.TextFilter;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.text.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.event.player.PlayerChatEvent;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Reusable chat text input, the sibling of {@link com.mythicmc.sandboxmc.input.AnvilInput} and {@link com.mythicmc.sandboxmc.sign.SignInput} for long text (anvil caps at ~50 characters).
 * The player's next chat message is cancelled (never broadcast) and handed to the callback; colour codes survive verbatim. The {@code [CANCEL]} button, or typing "cancel", passes null so the caller can reopen its menu.
 */
public final class ChatInput {

    private static final String CANCEL_WORD = "cancel";

    private static final ClickCallback.Options CANCEL_OPTIONS = ClickCallback.Options.builder()
            .lifetime(Duration.ofMinutes(10))
            .uses(1)
            .build();

    private record Pending(String prompt, String current, Consumer<String> callback) {
    }

    private static final Map<UUID, Pending> PENDING = new ConcurrentHashMap<>();

    public static void register() {
        MinecraftServer.getGlobalEventHandler().addListener(PlayerChatEvent.class, event -> {
            Player player = event.getPlayer();
            Pending pending = PENDING.remove(player.getUuid());
            if (pending == null) {
                return;
            }
            event.setCancelled(true);
            String message = event.getRawMessage();
            if (message != null && message.trim().equalsIgnoreCase(CANCEL_WORD)) {
                // Next tick: off the chat thread, so the callback can safely open a menu.
                player.scheduler().scheduleNextTick(() -> pending.callback().accept(null));
                return;
            }
            String result = message == null ? "" : message;
            player.scheduler().scheduleNextTick(() -> {
                // Blocked text is never handed to the caller: warn and re-prompt.
                if (TextFilter.rejectIfBlocked(player, result)) {
                    open(player, pending.prompt(), pending.current(), pending.callback());
                } else {
                    pending.callback().accept(result);
                }
            });
        });
    }

    public static void open(Player player, String prompt, Consumer<String> onInput) {
        open(player, prompt, null, onInput);
    }

    /**
     * Shows {@code current} so the player sees what they are replacing (chat cannot pre-fill). The echo is clickable and suggests the raw value (colour codes included) into the chat box via {@link ClickEvent#suggestCommand}.
     */
    public static void open(Player player, String prompt, String current, Consumer<String> onInput) {
        player.closeInventory();
        player.sendMessage(Text.color(prompt));
        if (current != null && !current.isBlank()) {
            player.sendMessage(Msg.plain(Msg.INFO, "<aqua>")
                    .append(Text.color(current))
                    .append(MiniText.mm(Strings.text("chat.chat-input.copy-hint")))
                    .clickEvent(ClickEvent.suggestCommand(current))
                    .hoverEvent(HoverEvent.showText(
                            MiniText.mm(Strings.text("chat.chat-input.copy-hover")))));
        }
        player.sendMessage(MiniText.mm(Strings.text("chat.chat-input.prompt-prefix"))
                .append(cancelButton(player))
                .append(MiniText.mm(Strings.text("chat.chat-input.prompt-suffix"))));
        PENDING.put(player.getUuid(), new Pending(prompt, current, onInput));
    }

    /**
     * The clickable {@code [CANCEL]}, so backing out costs a click; typing the cancel word left it in the player's chat history.
     * {@link ClickEvent#callback} not a command: Minestom serves it via the custom click-action packet, so no chat line or command is sent and nothing leaks into tab completion. Single use with a short life, since the callback is only good for its prompt.
     */
    private static Component cancelButton(Player player) {
        return MiniText.mm(Strings.text("chat.chat-input.cancel-button"))
                .clickEvent(ClickEvent.callback(audience -> cancel(player), CANCEL_OPTIONS))
                .hoverEvent(HoverEvent.showText(
                        MiniText.mm(Strings.text("chat.chat-input.cancel-hover"))));
    }

    /**
     * Backs out of the player's pending input; a no-op when there is none, so a stale button can't fire a second null through a callback whose menu moved on.
     */
    private static void cancel(Player player) {
        Pending pending = PENDING.remove(player.getUuid());
        if (pending == null) {
            return;
        }
        player.scheduler().scheduleNextTick(() -> pending.callback().accept(null));
    }

    private ChatInput() {
    }
}
