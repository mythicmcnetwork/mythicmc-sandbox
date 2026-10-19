package com.mythicmc.sandboxmc.build.tools;

import com.mythicmc.sandboxmc.build.commands.history.RedoCommand;
import com.mythicmc.sandboxmc.build.commands.history.UndoCommand;
import com.mythicmc.sandboxmc.build.menu.blueprints.BlueprintsCommand;
import net.minestom.server.MinecraftServer;
import net.minestom.server.command.builder.Command;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** BuildMode.registerAll skips a command whose alias collides, so a clash would silently drop a tool command. */
class WorldEditAliasesTest {
    private static final List<String> ALIASES = List.of(
            "/wand", "/set", "/re", "/rep", "/desel", "/sel", "/undo", "/redo", "/shift",
            "/sphere", "/cyl", "/pyramid", "/walls", "/paste", "/rotate", "/flip", "/mirror",
            "schem", "schematic", "/schem", "/schematic");

    @BeforeAll
    static void init() {
        MinecraftServer.init();
    }

    @Test
    void everyAliasIsRegisteredExactlyOnce() {
        List<Command> commands = new ArrayList<>(List.of(new UndoCommand(), new RedoCommand(), new BlueprintsCommand()));
        for (CreativeToolType type : CreativeToolType.values()) {
            CreativeTool<?, ?> tool = type.instantiate();
            if (tool != null) {
                commands.addAll(tool.createCommands());
            }
        }
        List<String> names = new ArrayList<>();
        for (Command command : commands) {
            names.add(command.getName());
            names.addAll(Arrays.asList(command.getAliases()));
        }
        for (String alias : ALIASES) {
            assertEquals(1, names.stream().filter(alias::equalsIgnoreCase).count(), alias);
        }
    }
}
