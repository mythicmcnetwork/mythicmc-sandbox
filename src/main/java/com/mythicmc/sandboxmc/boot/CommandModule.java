package com.mythicmc.sandboxmc.boot;

import com.mythicmc.sandboxmc.core.config.Env;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.cinematic.CinematicsCommand;
import com.mythicmc.sandboxmc.command.AdminCommand;
import com.mythicmc.sandboxmc.command.BackupCommand;
import com.mythicmc.sandboxmc.command.BlockTriggerCommand;
import com.mythicmc.sandboxmc.command.BrowseCommand;
import com.mythicmc.sandboxmc.command.ClearCommand;
import com.mythicmc.sandboxmc.command.DecorationsCommand;
import com.mythicmc.sandboxmc.command.FindCommand;
import com.mythicmc.sandboxmc.command.GeneratorsCommand;
import com.mythicmc.sandboxmc.command.GameModeCommand;
import com.mythicmc.sandboxmc.command.GameRulesCommand;
import com.mythicmc.sandboxmc.command.GiveCommand;
import com.mythicmc.sandboxmc.command.HeadsCommand;
import com.mythicmc.sandboxmc.command.CreditsCommand;
import com.mythicmc.sandboxmc.command.HelpCommand;
import com.mythicmc.sandboxmc.command.HologramCommand;
import com.mythicmc.sandboxmc.command.HouseCommand;
import com.mythicmc.sandboxmc.command.HouseMenuCommand;
import com.mythicmc.sandboxmc.command.InviteCommand;
import com.mythicmc.sandboxmc.command.ItemCommand;
import com.mythicmc.sandboxmc.command.NpcsCommand;
import com.mythicmc.sandboxmc.command.ParticlesCommand;
import com.mythicmc.sandboxmc.command.PerformanceCommand;
import com.mythicmc.sandboxmc.command.PlaceholdersCommand;
import com.mythicmc.sandboxmc.command.SandboxCommands;
import com.mythicmc.sandboxmc.command.SandboxMenuCommands;
import com.mythicmc.sandboxmc.command.SandboxReviewCommand;
import com.mythicmc.sandboxmc.command.ScoreboardCommand;
import com.mythicmc.sandboxmc.command.SetSpawnCommand;
import com.mythicmc.sandboxmc.command.SoundsCommand;
import com.mythicmc.sandboxmc.command.StarsCommand;
import com.mythicmc.sandboxmc.command.TestCommand;
import com.mythicmc.sandboxmc.command.WorldsCommand;
import com.mythicmc.sandboxmc.command.TeleportCommand;
import com.mythicmc.sandboxmc.command.TimeCommand;
import com.mythicmc.sandboxmc.command.UninviteCommand;
import com.mythicmc.sandboxmc.command.UnknownCommandNotice;
import com.mythicmc.sandboxmc.command.VanishCommand;
import com.mythicmc.sandboxmc.command.VisitCommand;
import com.mythicmc.sandboxmc.command.VisitorModeCommand;
import com.mythicmc.sandboxmc.customcommand.CommandsCommand;
import com.mythicmc.sandboxmc.engine.function.FunctionsCommand;
import com.mythicmc.sandboxmc.engine.preset.PresetsCommand;
import com.mythicmc.sandboxmc.gui.ComponentsCommand;
import com.mythicmc.sandboxmc.gui.GuisCommand;
import com.mythicmc.sandboxmc.npc.dialogue.DialoguePickCommand;
import com.mythicmc.sandboxmc.npc.dialogue.DialoguesCommand;
import com.mythicmc.sandboxmc.rank.Staff;
import com.mythicmc.sandboxmc.region.RegionsCommand;
import net.minestom.server.MinecraftServer;
import net.minestom.server.command.CommandManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class CommandModule {

    private static final Logger LOGGER = LoggerFactory.getLogger(CommandModule.class);

    private CommandModule() {
    }

    static void install(BootContext ctx) {
        Staff staff = new Staff();
        CommandManager commands = MinecraftServer.getCommandManager();
        SandboxCommands.register(commands, new HelpCommand());
        SandboxCommands.register(commands, new CreditsCommand());
        UnknownCommandNotice.install(commands);
        SandboxCommands.register(commands, new HouseCommand(ctx.houses, ctx.lastHouses));
        SandboxCommands.register(commands, new HouseMenuCommand());
        SandboxMenuCommands.registerAll(commands);
        SandboxCommands.register(commands, new VisitCommand(ctx.houses));
        SandboxCommands.register(commands, new InviteCommand());
        SandboxCommands.register(commands, new UninviteCommand());
        SandboxCommands.register(commands, new BrowseCommand(ctx.houses));
        SandboxCommands.register(commands, new GameModeCommand());
        SandboxCommands.register(commands, new TimeCommand());
        SandboxCommands.register(commands, new SetSpawnCommand(ctx.houses));
        SandboxCommands.register(commands, new GiveCommand(ctx.houses));
        SandboxCommands.register(commands, new BlockTriggerCommand());
        SandboxCommands.register(commands, new GameRulesCommand());
        SandboxCommands.register(commands, new VanishCommand());
        SandboxCommands.register(commands, new VisitorModeCommand());
        SandboxCommands.register(commands, new TeleportCommand(
                player -> SandboxServices.canManage(player, ctx.houses.byInstance(player.getInstance())),
                player -> {
                    var house = ctx.houses.byInstance(player.getInstance());
                    return house == null || SandboxServices.canManage(player, house);
                }));
        SandboxCommands.register(commands, new ClearCommand());
        SandboxCommands.register(commands, new NpcsCommand());
        SandboxCommands.register(commands, new DecorationsCommand());
        // /worlds: Divine+ worlds menu. /generators: the staff generator authoring tree + /generators reload.
        SandboxCommands.register(commands, new WorldsCommand(ctx.worlds));
        SandboxCommands.register(commands, new GeneratorsCommand(ctx.generators, ctx.worlds));
        // /hologram (alias /holo): the hologram list + create menu.
        SandboxCommands.register(commands, new HologramCommand());
        SandboxCommands.register(commands, new ItemCommand(ctx.houses));
        // Preview only.
        if (com.mythicmc.sandboxmc.util.Preview.enabled()) {
            SandboxCommands.register(commands, new HeadsCommand());
            com.mythicmc.sandboxmc.head.HeadCatalog.preload();
        }
        SandboxCommands.register(commands, new ScoreboardCommand());
        SandboxCommands.register(commands, new PlaceholdersCommand());
        SandboxCommands.register(commands, new FunctionsCommand(ctx.engine, ctx.houses, ctx.functionStore));
        SandboxCommands.register(commands, new CinematicsCommand(ctx.houses, ctx.cinematicStore));
        SandboxCommands.register(commands, new CommandsCommand(ctx.engine, ctx.houses, ctx.commandBehaviours));
        SandboxCommands.register(commands, new RegionsCommand(ctx.engine, ctx.houses));
        SandboxCommands.register(commands, new PresetsCommand());
        SandboxCommands.register(commands, new DialoguesCommand(ctx.engine, ctx.houses, ctx.dialogueStore));
        SandboxCommands.register(commands, new DialoguePickCommand(ctx.dialogues));
        SandboxCommands.register(commands, new GuisCommand(ctx.engine, ctx.houses, ctx.guiStore, ctx.componentStore));
        SandboxCommands.register(commands, new ComponentsCommand(ctx.engine, ctx.houses, ctx.componentStore));
        SandboxCommands.register(commands, new ParticlesCommand());
        SandboxCommands.register(commands, new SoundsCommand());
        SandboxCommands.register(commands, new FindCommand(ctx.houses, staff));
        SandboxCommands.register(commands, new AdminCommand(staff));
        SandboxCommands.register(commands, new SandboxReviewCommand(ctx.houses, staff));
        // Not registered at all unless SANDBOX_DEV is set; its own gate is admin rank.
        if (Env.getBool("SANDBOX_DEV", false)) {
            SandboxCommands.register(commands, new TestCommand(ctx.houses, staff));
            LOGGER.warn("SANDBOX_DEV is set: /test is registered. Never set this in production.");
        }
        SandboxCommands.register(commands, new BackupCommand(ctx.backups, ctx.houses, staff));
        SandboxCommands.register(commands, new PerformanceCommand(staff));
        SandboxCommands.register(commands, new StarsCommand(ctx.stars, ctx.houses));
        prepareGraph(commands);
    }

    /** Build Minestom's lazy shared graph before opening the socket; does not execute a command. */
    static void prepareGraph(CommandManager commands) {
        commands.parseCommand(commands.getConsoleSender(), "");
    }
}
