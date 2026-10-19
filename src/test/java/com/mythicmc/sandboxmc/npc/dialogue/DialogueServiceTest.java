package com.mythicmc.sandboxmc.npc.dialogue;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.*;
import com.mythicmc.sandboxmc.engine.action.OpenDialogueAction;
import net.kyori.adventure.text.Component;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.instance.RemoveEntityFromInstanceEvent;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.Material;
import net.minestom.server.network.packet.server.SendablePacket;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class DialogueServiceTest {
    @BeforeAll
    static void registries() {
        try { MinecraftServer.init(); } catch (IllegalStateException alreadyInitialized) { }
    }

    private static final class TestPlayer extends Player {
        Instance world;
        int replies;
        TestPlayer(Instance world) {
            super(new PlayerConnection() {
                @Override public void sendPacket(SendablePacket packet) { }
                @Override public SocketAddress getRemoteAddress() { return new InetSocketAddress(0); }
            }, new GameProfile(UUID.randomUUID(), "DialogueTest"));
            this.world = world;
        }
        @Override public Instance getInstance() { return world; }
        @Override public void sendMessage(Component message) {
            if (message.clickEvent() != null) replies++;
        }
    }

    private static final class Fixture {
        final Instance origin = MinecraftServer.getInstanceManager().createInstanceContainer();
        final Instance destination = MinecraftServer.getInstanceManager().createInstanceContainer();
        final TestPlayer player = new TestPlayer(origin);
        final Engine engine = new Engine();
        final DialogueServiceImpl service = new DialogueServiceImpl(engine, null, null);
        final GlobalEventHandler events = new GlobalEventHandler();
        final Map<String, Dialogue> dialogues = new HashMap<>();
        final List<Instance> writes = new ArrayList<>();
        Fixture() {
            service.setWorldDialogues(instance -> dialogues);
            service.register(events);
            engine.setDialogue(service);
            engine.registerAction(new OpenDialogueAction());
            engine.registerAction(new ActionType() {
                public String id() { return "record"; }
                public String displayName() { return "Record"; }
                public Material icon() { return Material.STONE; }
                public List<ParamSpec> params() { return List.of(); }
                public void execute(ActionContext ctx, JsonObject params) { writes.add(ctx.instance()); }
            });
        }
        DialogueOption dialogue(String id) {
            Dialogue dialogue = new Dialogue(id);
            DialogueOption option = new DialogueOption("Reply");
            dialogue.addNode("start").options().add(option);
            dialogues.put(id, dialogue);
            return option;
        }
        String open(String id) {
            service.open(player, null, id, engine.context(player, player.world));
            return currentReply();
        }
        @SuppressWarnings("unchecked")
        String currentReply() {
            try {
                var field = DialogueServiceImpl.class.getDeclaredField("sessions");
                field.setAccessible(true);
                DialogueSession session = ((Map<UUID, DialogueSession>) field.get(service)).get(player.getUuid());
                return "/dialoguepick " + session.token + " " + session.nodeId + " 0";
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
        }
        void choose(String command) {
            String[] args = command.split(" ");
            service.choose(player, args[1], args[2], Integer.parseInt(args[3]));
        }
    }

    @Test
    void oldReplyCannotExecuteInAnotherInstance() {
        Fixture f = new Fixture();
        f.dialogue("a").actions.add(new ActionInstance("record", new JsonObject()));
        String reply = f.open("a");
        f.player.world = f.destination;
        f.choose(reply);
        assertTrue(f.writes.isEmpty());
        assertFalse(f.service.isOpen(f.player));
    }

    @Test
    void isOpenClearsSessionInAnotherInstance() {
        Fixture f = new Fixture();
        f.dialogue("a");
        f.open("a");
        f.player.world = f.destination;
        assertFalse(f.service.isOpen(f.player));
        f.player.world = f.origin;
        assertFalse(f.service.isOpen(f.player));
    }

    @Test
    void staleOpeningContextCannotStartConversationInDestination() {
        Fixture f = new Fixture();
        f.dialogue("a");
        f.player.world = f.destination;
        f.service.open(f.player, null, "a", f.engine.context(f.player, f.origin));
        assertFalse(f.service.isOpen(f.player));
        assertEquals(0, f.player.replies);
    }

    @Test
    void sameInstanceReplyStillExecutesAndEnds() {
        Fixture f = new Fixture();
        f.dialogue("a").actions.add(new ActionInstance("record", new JsonObject()));
        f.choose(f.open("a"));
        assertEquals(List.of(f.origin), f.writes);
        assertFalse(f.service.isOpen(f.player));
    }

    @Test
    void departureInvalidatesReplyEvenAfterReturning() {
        Fixture f = new Fixture();
        f.dialogue("a").actions.add(new ActionInstance("record", new JsonObject()));
        String reply = f.open("a");
        f.events.call(new RemoveEntityFromInstanceEvent(f.origin, f.player));
        f.choose(reply);
        assertTrue(f.writes.isEmpty());
        assertFalse(f.service.isOpen(f.player));
    }

    @Test
    void disconnectEndsConversation() {
        Fixture f = new Fixture();
        f.dialogue("a");
        f.open("a");
        f.events.call(new PlayerDisconnectEvent(f.player));
        assertFalse(f.service.isOpen(f.player));
    }

    @Test
    void terminalReplyPreservesNewDialogue() { replacementSurvives(false); }

    @Test
    void continuingReplyPreservesNewDialogue() { replacementSurvives(true); }

    private void replacementSurvives(boolean continues) {
        Fixture f = new Fixture();
        DialogueOption option = f.dialogue("a");
        if (continues) {
            option.gotoNode = "next";
            f.dialogues.get("a").addNode("next").options().add(new DialogueOption("Old next"));
        }
        JsonObject params = new JsonObject();
        params.addProperty("dialogue", "b");
        option.actions.add(new ActionInstance("open_dialogue", params));
        f.dialogue("b").actions.add(new ActionInstance("record", new JsonObject()));
        f.choose(f.open("a"));
        assertTrue(f.service.isOpen(f.player));
        assertEquals(2, f.player.replies, "only the new dialogue should be presented");
        f.choose(f.currentReply());
        assertEquals(List.of(f.origin), f.writes);
        assertFalse(f.service.isOpen(f.player));
    }
}
