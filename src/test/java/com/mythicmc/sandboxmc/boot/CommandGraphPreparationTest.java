package com.mythicmc.sandboxmc.boot;

import com.mythicmc.sandboxmc.support.ScopeTestPlayer;
import net.minestom.server.MinecraftServer;
import net.minestom.server.command.CommandManager;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class CommandGraphPreparationTest {
    @BeforeAll static void init() {
        try { MinecraftServer.init(); } catch (IllegalStateException alreadyInitialized) { }
    }

    @Test void preparationBuildsSharedGraphWithoutRunningExecutorsPermissionsOrDefaults() throws Exception {
        CommandManager manager = new CommandManager();
        AtomicInteger conditions = new AtomicInteger(), executions = new AtomicInteger(), defaults = new AtomicInteger();
        var allowed = new ScopeTestPlayer(null);
        var denied = new ScopeTestPlayer(null);
        Command guarded = new Command("guarded");
        guarded.setCondition((sender, input) -> {
            conditions.incrementAndGet();
            return sender == allowed;
        });
        guarded.setDefaultExecutor((sender, context) -> executions.incrementAndGet());
        var value = ArgumentType.Integer("value").setDefaultValue(sender -> {
            defaults.incrementAndGet();
            return 1;
        });
        guarded.addSyntax((sender, context) -> executions.incrementAndGet(), value);
        manager.register(guarded);
        assertNull(cachedGraph(manager));

        CommandModule.prepareGraph(manager);
        Object graph = cachedGraph(manager);
        assertNotNull(graph, "first player should reuse the graph built at boot");
        assertEquals(0, conditions.get());
        assertEquals(0, executions.get());
        assertEquals(0, defaults.get());
        CommandModule.prepareGraph(manager);
        assertSame(graph, cachedGraph(manager));

        var visible = manager.createDeclareCommandsPacket(allowed);
        var hidden = manager.createDeclareCommandsPacket(denied);
        assertTrue(visible.nodes().stream().anyMatch(node -> "guarded".equals(node.name)));
        assertFalse(hidden.nodes().stream().anyMatch(node -> "guarded".equals(node.name)));
        assertTrue(conditions.get() >= 2, "permission filtering still happens per real declaration recipient");
        assertEquals(0, executions.get());
        assertEquals(0, defaults.get());
        assertSame(graph, cachedGraph(manager));
    }

    @Test void laterRegistrationStillInvalidatesThePreparedGraph() throws Exception {
        CommandManager manager = new CommandManager();
        manager.register(new Command("initial"));
        CommandModule.prepareGraph(manager);
        Object original = cachedGraph(manager);
        manager.register(new Command("later"));
        assertNull(cachedGraph(manager));
        CommandModule.prepareGraph(manager);
        assertNotSame(original, cachedGraph(manager));
        var packet = manager.createDeclareCommandsPacket(new ScopeTestPlayer(null));
        assertTrue(packet.nodes().stream().anyMatch(node -> "later".equals(node.name)));
    }

    private static Object cachedGraph(CommandManager manager) throws Exception {
        var field = CommandManager.class.getDeclaredField("cachedGraph");
        field.setAccessible(true);
        return field.get(manager);
    }
}
