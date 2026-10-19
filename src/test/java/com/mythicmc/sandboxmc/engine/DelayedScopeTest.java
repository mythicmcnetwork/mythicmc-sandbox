package com.mythicmc.sandboxmc.engine;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.action.DelayAction;
import com.mythicmc.sandboxmc.engine.action.GiveItemAction;
import com.mythicmc.sandboxmc.support.ScopeTestPlayer;
import net.minestom.server.MinecraftServer;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.instance.AddEntityToInstanceEvent;
import net.minestom.server.event.player.PlayerSpawnEvent;
import net.minestom.server.event.instance.RemoveEntityFromInstanceEvent;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.Material;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import java.util.Arrays;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class DelayedScopeTest {
    @BeforeAll static void init() {
        try { MinecraftServer.init(); } catch (IllegalStateException ignored) { }
    }
    static class Fixture {
        final Instance origin = MinecraftServer.getInstanceManager().createInstanceContainer();
        final Instance destination = MinecraftServer.getInstanceManager().createInstanceContainer();
        final ScopeTestPlayer player = new ScopeTestPlayer(origin);
        final GlobalEventHandler events = new GlobalEventHandler();
        final Engine engine = new Engine();
        Fixture() {
            engine.registerLifecycle(events);
            engine.registerAction(new GiveItemAction());
            engine.registerAction(new DelayAction());
        }
        ActionContext context() { return engine.context(player, player.world); }
        void leave() { events.call(new RemoveEntityFromInstanceEvent(player.world, player)); player.world = destination; }
        void enter(Instance world) { player.world = world; events.call(new PlayerSpawnEvent(player, world, false)); }
        void tick() { for (int i = 0; i < 5; i++) player.scheduler().processTick(); }
        boolean rewarded() { return Arrays.stream(player.getInventory().getItemStacks()).anyMatch(s -> s.material() == Material.DIAMOND); }
        void queue(ActionContext ctx, ActionInstance action) { engine.run(List.of(delay(action)), ctx); }
    }
    static ActionInstance reward() {
        JsonObject params = new JsonObject(); params.addProperty("material", "minecraft:diamond");
        return new ActionInstance("give_item", params);
    }
    static ActionInstance delay(ActionInstance action) {
        JsonObject params = new JsonObject(); params.addProperty("ticks", "1");
        NestedList.writeActions(params, "body", List.of(action));
        return new ActionInstance("delay", params);
    }
    @Test void sameVisitStillReceivesReward() {
        Fixture f = new Fixture(); f.queue(f.context(), reward()); f.tick(); assertTrue(f.rewarded());
    }
    @Test void departureCancelsRewardInDestination() {
        Fixture f = new Fixture(); f.queue(f.context(), reward()); f.leave(); f.enter(f.destination); f.tick(); assertFalse(f.rewarded());
    }
    @Test void returnDoesNotReviveOldWorkButNewWorkRuns() {
        Fixture f = new Fixture(); f.queue(f.context(), reward()); f.leave(); f.enter(f.origin); f.tick(); assertFalse(f.rewarded());
        f.queue(f.context(), reward()); f.tick(); assertTrue(f.rewarded());
    }
    @Test void nestedDelayAndContextCopiesKeepOriginalVisit() {
        Fixture f = new Fixture(); f.queue(f.context().withData("extra", "value"), delay(reward()));
        f.player.scheduler().processTick(); f.leave(); f.enter(f.origin); f.tick(); assertFalse(f.rewarded());
    }
    @Test void cancelledTransferDoesNotCancelCurrentVisit() {
        Fixture f = new Fixture(); f.queue(f.context(), reward());
        AddEntityToInstanceEvent attempt = new AddEntityToInstanceEvent(f.destination, f.player);
        f.events.call(attempt); attempt.setCancelled(true);
        f.tick(); assertTrue(f.rewarded());
    }
    @Test void playerlessWorldDelayStillRuns() {
        Fixture f = new Fixture(); int[] ran = {0};
        f.engine.registerAction(new ActionType() {
            public String id() { return "record"; }
            public String displayName() { return "Record"; }
            public Material icon() { return Material.STONE; }
            public List<ParamSpec> params() { return List.of(); }
            public void execute(ActionContext ctx, JsonObject params) { ran[0]++; }
        });
        f.queue(f.engine.context(null, f.origin), new ActionInstance("record", null));
        for (int i = 0; i < 5; i++) f.origin.scheduler().processTick();
        assertEquals(1, ran[0]);
    }
    @Test void disconnectRevokesAlreadyQueuedWork() {
        Fixture f = new Fixture(); f.queue(f.context(), reward());
        f.events.call(new PlayerDisconnectEvent(f.player)); f.tick(); assertFalse(f.rewarded());
    }
    @Test void leaveTriggerCanRunImmediatelyButCannotQueueWorkForAReturn() {
        Fixture f = new Fixture(); f.events.call(new RemoveEntityFromInstanceEvent(f.origin, f.player));
        f.queue(f.context(), reward()); f.enter(f.origin); f.tick(); assertFalse(f.rewarded());
        f.engine.run(List.of(reward()), f.context()); assertTrue(f.rewarded());
    }
    @Test void foreachCopyCannotSurviveItsInitiatorsDeparture() {
        Fixture f = new Fixture(); ScopeTestPlayer initiator = new ScopeTestPlayer(f.origin);
        ActionContext ctx = f.engine.context(initiator, f.origin).withForeachTarget(f.player);
        f.queue(ctx, reward()); f.events.call(new RemoveEntityFromInstanceEvent(f.origin, initiator));
        f.tick(); assertFalse(f.rewarded());
    }
    @Test void foreachCopyCannotSurviveItsTargetsReturn() {
        Fixture f = new Fixture(); ScopeTestPlayer initiator = new ScopeTestPlayer(f.origin);
        f.queue(f.engine.context(initiator, f.origin).withForeachTarget(f.player), reward());
        f.leave(); f.enter(f.origin); f.tick(); assertFalse(f.rewarded());
    }
    @Test void delayedChainStopsIfAnEarlierActionTransfersThePlayer() {
        Fixture f = new Fixture();
        f.engine.registerAction(new ActionType() {
            public String id() { return "transfer"; }
            public String displayName() { return "Transfer"; }
            public Material icon() { return Material.STONE; }
            public List<ParamSpec> params() { return List.of(); }
            public void execute(ActionContext ctx, JsonObject params) { f.leave(); f.enter(f.destination); }
        });
        JsonObject params = new JsonObject(); params.addProperty("ticks", "1");
        NestedList.writeActions(params, "body", List.of(new ActionInstance("transfer", null), reward()));
        f.engine.run(List.of(new ActionInstance("delay", params)), f.context());
        f.tick(); assertFalse(f.rewarded());
    }
}
