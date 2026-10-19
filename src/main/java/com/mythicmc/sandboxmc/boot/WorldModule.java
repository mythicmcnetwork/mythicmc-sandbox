package com.mythicmc.sandboxmc.boot;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.particle.AmbientTool;
import com.mythicmc.sandboxmc.placeholder.WorldPlaceholders;
import com.mythicmc.sandboxmc.scoreboard.WorldBoard;
import com.mythicmc.sandboxmc.scoreboard.WorldBoardSource;
import com.mythicmc.sandboxmc.util.SandboxPaths;
import com.mythicmc.sandboxmc.worldgen.DecorationStore;
import com.mythicmc.sandboxmc.worldgen.WorldStore;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorStore;

/**
 * Runs between the engine's two phases: dialogue, function and stat services need a second resolver so
 * a decoration NPC in a world can still fire.
 */
final class WorldModule {

    private WorldModule() {
    }

    static void install(BootContext ctx) {
        ctx.decorations = new DecorationStore(SandboxPaths.data("players", "decorations"));
        ctx.generators = new GeneratorStore(SandboxPaths.data("generators"));
        ctx.generators.loadAll();
        ctx.worlds = new WorldStore(SandboxPaths.data("worlds"), ctx.decorations, ctx.generators);
        ctx.worlds.loadAll();
        ctx.worlds.startDeletedPurge();
        ctx.worlds.startIdleUnload();
        SandboxServices.setWorlds(ctx.worlds);
        ctx.dialogues.setWorldDialogues(ctx.worlds::dialoguesFor);
        ctx.functionService.setWorldFunctions(ctx.worlds::functionsFor);
        ctx.statService.setWorldStats(ctx.worlds::scopeFor);
        WorldStore worlds = ctx.worlds;
        ctx.board.setWorldSource(instance -> worlds.byInstance(instance) == null ? null
                : new WorldBoardSource.Info(WorldBoard.TITLE, WorldBoard.lines()));
        WorldPlaceholders.registerAll(ctx.worlds);
        AmbientTool.register(ctx.houses);
    }
}
