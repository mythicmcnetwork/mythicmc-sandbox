package com.mythicmc.sandboxmc.npc.dialogue;

import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.DialogueService;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.instance.RemoveEntityFromInstanceEvent;
import net.minestom.server.event.player.PlayerDisconnectEvent;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;

/**
 * The {@link DialogueService} behind the engine's {@code open_dialogue} action. The primary presenter is clickable chat
 * ({@code /dialoguepick <token> <index>}, see {@link DialoguePickCommand}); {@link DialogueGuiMenu} is an optional GUI fallback.
 * Every choice goes through {@link #choose}, which re-checks the option's conditions, runs its actions via {@link Engine#run},
 * then advances or ends. Sessions are keyed by player uuid; a per-session token guards against stale clicks.
 */
public final class DialogueServiceImpl implements DialogueService {

    private final Engine engine;
    private final HouseManager houses;
    private final DialogueStore store;

    private final Map<UUID, DialogueSession> sessions = new ConcurrentHashMap<>();

    private Function<Instance, Map<String, Dialogue>> worldDialogues = instance -> null;

    public DialogueServiceImpl(Engine engine, HouseManager houses, DialogueStore store) {
        this.engine = engine;
        this.houses = houses;
        this.store = store;
    }

    /** Leaving ends the conversation, even if the player later returns to the same instance. */
    public void register(GlobalEventHandler events) {
        events.addListener(RemoveEntityFromInstanceEvent.class, event -> {
            if (event.getEntity() instanceof Player player) {
                DialogueSession session = sessions.get(player.getUuid());
                if (session != null && session.instance == event.getInstance()) {
                    sessions.remove(player.getUuid(), session);
                }
            }
        });
        events.addListener(PlayerDisconnectEvent.class, event -> end(event.getPlayer()));
    }

    public DialogueStore store() {
        return store;
    }

    public void setWorldDialogues(Function<Instance, Map<String, Dialogue>> resolver) {
        this.worldDialogues = resolver != null ? resolver : (instance -> null);
    }

    private Dialogue resolve(House house, Instance instance, String dialogueId) {
        if (house != null) {
            return store.get(house, dialogueId);
        }
        if (instance != null) {
            Map<String, Dialogue> worldScope = worldDialogues.apply(instance);
            if (worldScope != null) {
                return worldScope.get(dialogueId);
            }
        }
        return null;
    }

    @Override
    public void open(Player player, House house, String dialogueId, ActionContext ctx) {
        Instance instance = ctx != null ? ctx.instance() : (player != null ? player.getInstance() : null);
        start(player, house, instance, dialogueId, DialogueSession.Mode.CHAT);
    }

    @Override
    public Collection<String> ids(House house) {
        return house == null ? List.of() : List.copyOf(store.dialogues(house).keySet());
    }

    @Override
    public boolean isOpen(Player player) {
        return player != null && activeSession(player) != null;
    }

    private void start(Player player, House house, Instance instance, String dialogueId,
                       DialogueSession.Mode mode) {
        if (player == null || instance == null || player.getInstance() != instance) {
            return;
        }
        Dialogue dialogue = resolve(house, instance, dialogueId);
        if (dialogue == null) {
            Msg.notFound(player, Strings.text("npc.dialogue.dialogue-service-impl.not-available"));
            return;
        }
        DialogueNode start = dialogue.startNode();
        if (start == null) {
            Msg.oops(player, Strings.text("npc.dialogue.dialogue-service-impl.nothing-to-say"));
            return;
        }
        String token = Long.toHexString(ThreadLocalRandom.current().nextLong());
        DialogueSession session = new DialogueSession(token, house, instance, dialogueId, start.id, mode);
        sessions.put(player.getUuid(), session);
        present(player, session);
    }

    private void present(Player player, DialogueSession session) {
        if (activeSession(player) != session) {
            return;
        }
        Dialogue dialogue = resolve(session.house, session.instance, session.dialogueId);
        DialogueNode node = dialogue == null ? null : dialogue.nodes().get(session.nodeId);
        if (node == null) {
            end(player);
            return;
        }
        if (session.mode == DialogueSession.Mode.GUI) {
            new DialogueGuiMenu(this, session, node, contextFor(player)).open(player);
        } else {
            presentChat(player, session, node);
        }
    }

    private void presentChat(Player player, DialogueSession session, DialogueNode node) {
        ActionContext ctx = contextFor(player);
        player.sendMessage(Component.empty());
        Component line = ctx.render(node.text);
        if (line != null) {
            player.sendMessage(line);
        }
        player.sendMessage(Component.empty());

        int shown = 0;
        List<DialogueOption> options = node.options();
        for (int i = 0; i < options.size(); i++) {
            DialogueOption option = options.get(i);
            if (!optionVisible(option, ctx)) {
                continue;
            }
            shown++;
            player.sendMessage(optionLine(option, i, shown, session.token, node.id, ctx));
        }
        if (shown == 0) {
            Msg.line(player, Strings.text("npc.dialogue.dialogue-service-impl.end-of-conversation"));
            end(player);
        }
    }

    private Component optionLine(DialogueOption option, int index, int number, String token, String nodeId, ActionContext ctx) {
        boolean continues = option.gotoNode != null && !option.gotoNode.isBlank();
        Component hover = MiniText.mm(Strings.text(continues
                        ? "npc.dialogue.dialogue-service-impl.option.continues" : "npc.dialogue.dialogue-service-impl.option.ends"))
                .append(Component.newline())
                .append(MiniText.mm(Strings.text("npc.dialogue.dialogue-service-impl.option.click")));
        Component framing = MiniText.mm("<dark_gray> ‣ <light_purple>" + number + ". <white>");
        // The click carries the node id too, so a click on a line the conversation has moved past is recognised as
        // stale.
        Component label = ctx.render(option.label);
        return framing.append(label == null ? Component.empty() : label)
                .clickEvent(ClickEvent.runCommand("/dialoguepick " + token + " " + nodeId + " " + index))
                .hoverEvent(HoverEvent.showText(hover));
    }

    /** Applies a chosen option; shared by the chat dispatcher and the GUI fallback. */
    public void choose(Player player, String token, String nodeId, int index) {
        DialogueSession session = activeSession(player);
        if (session == null) {
            Msg.line(player, Strings.text("npc.dialogue.dialogue-service-impl.session-ended"));
            return;
        }
        Dialogue dialogue = resolve(session.house, session.instance, session.dialogueId);
        DialogueNode node = dialogue == null ? null : dialogue.nodes().get(session.nodeId);
        if (node == null) {
            end(player);
            return;
        }
        // A stale click (token or node mismatch) re-shows the live prompt rather than doing nothing, which also stops a
        // fast double-click running an option twice.
        if (!session.token.equals(token) || !session.nodeId.equals(nodeId)) {
            Msg.line(player, Strings.text("npc.dialogue.dialogue-service-impl.stale-reply"));
            present(player, session);
            return;
        }
        List<DialogueOption> options = node.options();
        if (index < 0 || index >= options.size()) {
            return;
        }
        DialogueOption option = options.get(index);
        ActionContext ctx = contextFor(player);
        if (!optionVisible(option, ctx)) {
            return;
        }
        engine.run(option.actions(), ctx);
        if (activeSession(player) != session) {
            return;
        }

        String next = option.gotoNode;
        if (next == null || next.isBlank() || dialogue.nodes().get(next) == null) {
            end(player);
            return;
        }
        session.nodeId = next;
        present(player, session);
    }

    public void end(Player player) {
        sessions.remove(player.getUuid());
    }

    boolean optionVisible(DialogueOption option, ActionContext ctx) {
        return engine.testAll(option.showConditions(), ctx, option.showMatch());
    }

    private DialogueSession activeSession(Player player) {
        DialogueSession session = sessions.get(player.getUuid());
        if (session != null && (session.instance == null || session.instance != player.getInstance())) {
            sessions.remove(player.getUuid(), session);
            return null;
        }
        return session;
    }

    private ActionContext contextFor(Player player) {
        return engine.context(player, player.getInstance());
    }
}
