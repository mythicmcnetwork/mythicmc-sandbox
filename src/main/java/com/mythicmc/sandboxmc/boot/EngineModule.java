package com.mythicmc.sandboxmc.boot;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.audit.BlockAudit;
import com.mythicmc.sandboxmc.blocktrigger.BlockTriggerRuntime;
import com.mythicmc.sandboxmc.blocktrigger.BlockTriggerStore;
import com.mythicmc.sandboxmc.blocktrigger.BlockTriggerWand;
import com.mythicmc.sandboxmc.cinematic.CinematicServiceImpl;
import com.mythicmc.sandboxmc.cinematic.CinematicStore;
import com.mythicmc.sandboxmc.customcommand.CommandBehaviourStore;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.engine.action.Actions;
import com.mythicmc.sandboxmc.engine.condition.Conditions;
import com.mythicmc.sandboxmc.engine.function.FunctionServiceImpl;
import com.mythicmc.sandboxmc.engine.function.FunctionStore;
import com.mythicmc.sandboxmc.engine.preset.HousePresetStore;
import com.mythicmc.sandboxmc.engine.preset.PlayerPresetStore;
import com.mythicmc.sandboxmc.engine.preset.Presets;
import com.mythicmc.sandboxmc.engine.stat.StatServiceImpl;
import com.mythicmc.sandboxmc.engine.stat.StatStore;
import com.mythicmc.sandboxmc.engine.trigger.BehaviourRuntime;
import com.mythicmc.sandboxmc.engine.trigger.CommandBehaviourRuntime;
import com.mythicmc.sandboxmc.engine.trigger.ItemBehaviourRuntime;
import com.mythicmc.sandboxmc.engine.trigger.Triggers;
import com.mythicmc.sandboxmc.gui.ComponentStore;
import com.mythicmc.sandboxmc.gui.GuiServiceImpl;
import com.mythicmc.sandboxmc.gui.GuiStore;
import com.mythicmc.sandboxmc.item.ItemBehaviourStore;
import com.mythicmc.sandboxmc.npc.dialogue.DialogueServiceImpl;
import com.mythicmc.sandboxmc.npc.dialogue.DialogueStore;
import com.mythicmc.sandboxmc.particle.ParticleManager;
import com.mythicmc.sandboxmc.particle.ParticleServiceImpl;
import com.mythicmc.sandboxmc.particle.ParticleStore;
import com.mythicmc.sandboxmc.placeholder.HousePlaceholders;
import com.mythicmc.sandboxmc.plot.ItemPickup;
import com.mythicmc.sandboxmc.region.RegionEnforcement;
import com.mythicmc.sandboxmc.region.RegionEvents;
import com.mythicmc.sandboxmc.region.RegionRuntime;
import com.mythicmc.sandboxmc.region.RegionServiceImpl;
import com.mythicmc.sandboxmc.region.RegionTool;
import com.mythicmc.sandboxmc.schedule.HouseScheduler;
import com.mythicmc.sandboxmc.schedule.ScheduleStore;
import com.mythicmc.sandboxmc.scoreboard.BoardServiceImpl;
import com.mythicmc.sandboxmc.session.PvpService;
import com.mythicmc.sandboxmc.util.NameCache;
import com.mythicmc.sandboxmc.util.SandboxPaths;
import com.mythicmc.sandboxmc.worldedit.BlueprintStore;
import com.mythicmc.sandboxmc.worldgen.gen.BiomeRegistrySync;

/**
 * Two phases: install builds the engine and stores; WorldModule hangs world-scoped resolvers off them;
 * installRuntimes starts the runtimes after both.
 */
final class EngineModule {

    private EngineModule() {
    }

    static void install(BootContext ctx) {
        ctx.engine = new Engine();
        ctx.engine.setHouses(ctx.houses::byInstance);
        ctx.statStore = new StatStore(SandboxPaths.data("sandbox", "stats"));
        ctx.statService = new StatServiceImpl(ctx.statStore, ctx.houses);
        ctx.engine.setStats(ctx.statService);
        // Register stat placeholders as soon as a house loads so leaderboards resolve live tokens
        // after a restart.
        StatServiceImpl statService = ctx.statService;
        ctx.functionStore = new FunctionStore(SandboxPaths.data("sandbox", "functions"));
        FunctionStore functionStore = ctx.functionStore;
        ctx.houses.onHouseLoaded(house -> {
            // Cold house creation runs off-tick; preload so the first placeholder does not parse
            // synchronously in PlayerSpawnEvent.
            functionStore.preload(house);
            statService.keys(house).forEach(statService::ensureRegistered);
        });
        ctx.functionService = new FunctionServiceImpl(ctx.functionStore);
        ctx.engine.setFunctions(ctx.functionService);
        ctx.scheduleStore = new ScheduleStore(SandboxPaths.data("sandbox", "schedules"));
        // SessionModule registers playback exits before player state is captured; shutdown stops every
        // camera before profiles are saved.
        ctx.cinematicStore = new CinematicStore(SandboxPaths.data("sandbox", "cinematics"));
        SandboxServices.setCinematics(ctx.cinematicStore);
        ctx.engine.setCinematics(new CinematicServiceImpl(ctx.cinematicStore));
        ctx.itemBehaviours = new ItemBehaviourStore(SandboxPaths.data("sandbox", "item-behaviours"));
        ctx.commandBehaviours =
                new CommandBehaviourStore(SandboxPaths.data("sandbox", "command-behaviours"));
        ctx.blockTriggers = new BlockTriggerStore(SandboxPaths.data("sandbox", "block-triggers"));
        SandboxServices.setBlockTriggers(ctx.blockTriggers);
        ctx.dialogueStore = new DialogueStore(SandboxPaths.data("sandbox", "dialogues"));
        ctx.dialogues = new DialogueServiceImpl(ctx.engine, ctx.houses, ctx.dialogueStore);
        ctx.dialogues.register(ctx.events);
        ctx.engine.setDialogue(ctx.dialogues);
        ctx.guiStore = new GuiStore(SandboxPaths.data("sandbox", "guis"));
        ctx.componentStore = new ComponentStore(SandboxPaths.data("sandbox", "components"));
        ctx.engine.setGui(new GuiServiceImpl(ctx.engine, ctx.guiStore, ctx.componentStore));
        ctx.particleStore = new ParticleStore(SandboxPaths.data("players", "particle-trails.json"));
        ParticleManager.init(ctx.particleStore);
        ParticleManager.register(ctx.events);

        ctx.particles = new ParticleServiceImpl(ctx.particleStore);
        ctx.engine.setParticles(ctx.particles);
        // Injected here so every board action is live before the first house entry fires.
        ctx.engine.setBoard(new BoardServiceImpl(ctx.scriptedBoards, ctx.board));
        ctx.regions = new RegionServiceImpl();
        ctx.engine.setRegions(ctx.regions);
        PvpService.setRegions(ctx.regions);
        HousePresetStore housePresets = new HousePresetStore(SandboxPaths.data("sandbox", "presets"));
        ctx.houses.registerDataStore(housePresets.archiveStore());
        PlayerPresetStore playerPresets = new PlayerPresetStore(SandboxPaths.data("players", "presets.json"));
        ctx.presets = new Presets(housePresets, playerPresets);
        ctx.blueprints = new BlueprintStore(SandboxPaths.data("players", "blueprints"));
        ctx.blueprints.startDeletedPurge();
    }

    /** Runs after WorldModule so shared worlds' dialogues and functions resolve. */
    static void installRuntimes(BootContext ctx) {
        ctx.houses.registerDataStore(ctx.statStore);
        ctx.houses.registerDataStore(ctx.functionStore.archiveStore(), ctx.functionStore::forgetSeeds);
        ctx.houses.registerDataStore(ctx.scheduleStore.archiveStore());
        ctx.houses.registerDataStore(ctx.cinematicStore.archiveStore());
        ctx.houses.registerDataStore(ctx.itemBehaviours.archiveStore());
        ctx.houses.registerDataStore(ctx.commandBehaviours.archiveStore());
        ctx.houses.registerDataStore(ctx.blockTriggers.archiveStore());
        ctx.houses.registerDataStore(ctx.dialogueStore.archiveStore());
        ctx.houses.registerDataStore(ctx.guiStore.archiveStore());
        ctx.houses.registerDataStore(ctx.componentStore.archiveStore());

        ctx.engine.registerLifecycle(ctx.events);
        Actions.registerAll(ctx.engine);
        Conditions.registerAll(ctx.engine);
        Triggers.registerAll(ctx.engine);
        BehaviourRuntime.init(ctx.engine, ctx.houses);
        // Without the per-tick refill the first busy tick drains the allowance and NPCs never repath.
        com.mythicmc.sandboxmc.npc.nav.NpcNav.start();
        // After the world-bounds listeners, so its view changes sit on top of the bound enforcement.
        RegionRuntime.init(ctx.engine, ctx.houses, ctx.regions);
        // Before the other region listeners: a tool click must be cancelled before anything reads it as an edit.
        RegionTool.register(ctx.houses);
        RegionRuntime.register();
        RegionEnforcement.register(ctx.houses, ctx.regions);
        RegionEvents.registerPickup(ctx.houses, ctx.regions);
        // After RegionEnforcement and the region item_pickup behaviours, which may refuse a pickup first.
        ItemPickup.register(ctx.events);
        // Baked into the instance; already-connected players see it on rejoin.
        BiomeRegistrySync.register(ctx.events);
        SandboxServices.install(ctx.engine, ctx.houses, ctx.statStore, ctx.statService, ctx.functionStore,
                ctx.dialogueStore, ctx.particles, ctx.skins, ctx.presets, ctx.blueprints, ctx.decorations,
                ctx.guiStore, ctx.componentStore, ctx.itemBehaviours, ctx.scheduleStore);
        HouseScheduler.start(ctx.engine, ctx.houses, ctx.scheduleStore);
        // Reads SandboxServices at fire time, so after install.
        ItemBehaviourRuntime.register();
        CommandBehaviourRuntime.init(ctx.engine, ctx.houses, ctx.commandBehaviours);
        CommandBehaviourRuntime.register();
        // AFTER VisitGuard on purpose: takes the final say on a break's cancel state.
        BlockTriggerRuntime.register();
        BlockTriggerWand.register();
        // After every guard above: an event they cancelled never fires a region behaviour.
        RegionEvents.register(ctx.houses, ctx.regions);
        // After VisitGuard, WorldBounds and the block triggers: a placement they cancelled is not an
        // edit.
        BlockAudit.register(ctx.events);
        HousePlaceholders.registerAll(ctx.houses, ctx.functionStore, ctx.dialogueStore);
        NameCache.register(ctx.events);
    }
}
