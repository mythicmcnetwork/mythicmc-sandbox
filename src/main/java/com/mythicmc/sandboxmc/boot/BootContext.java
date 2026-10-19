package com.mythicmc.sandboxmc.boot;

import com.mythicmc.sandboxmc.core.skin.Skins;
import com.mythicmc.sandboxmc.backup.BackupHooks;
import com.mythicmc.sandboxmc.blocktrigger.BlockTriggerStore;
import com.mythicmc.sandboxmc.cinematic.CinematicStore;
import com.mythicmc.sandboxmc.customcommand.CommandBehaviourStore;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.engine.function.FunctionServiceImpl;
import com.mythicmc.sandboxmc.engine.function.FunctionStore;
import com.mythicmc.sandboxmc.engine.preset.Presets;
import com.mythicmc.sandboxmc.engine.stat.StatServiceImpl;
import com.mythicmc.sandboxmc.engine.stat.StatStore;
import com.mythicmc.sandboxmc.gui.ComponentStore;
import com.mythicmc.sandboxmc.gui.GuiStore;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.house.LastHouseStore;
import com.mythicmc.sandboxmc.item.ItemBehaviourStore;
import com.mythicmc.sandboxmc.mail.Mailbox;
import com.mythicmc.sandboxmc.npc.dialogue.DialogueServiceImpl;
import com.mythicmc.sandboxmc.npc.dialogue.DialogueStore;
import com.mythicmc.sandboxmc.particle.ParticleServiceImpl;
import com.mythicmc.sandboxmc.particle.ParticleStore;
import com.mythicmc.sandboxmc.plot.PlotInventories;
import com.mythicmc.sandboxmc.profile.PlayerProfiles;
import com.mythicmc.sandboxmc.region.RegionServiceImpl;
import com.mythicmc.sandboxmc.schedule.ScheduleStore;
import com.mythicmc.sandboxmc.scoreboard.Board;
import com.mythicmc.sandboxmc.scoreboard.ScriptedBoards;
import com.mythicmc.sandboxmc.session.BetaAllowlist;
import com.mythicmc.sandboxmc.stars.StarService;
import com.mythicmc.sandboxmc.stars.StarStore;
import com.mythicmc.sandboxmc.worldedit.BlueprintStore;
import com.mythicmc.sandboxmc.worldgen.DecorationStore;
import com.mythicmc.sandboxmc.worldgen.WorldStore;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorStore;
import net.minestom.server.event.GlobalEventHandler;

/**
 * Each field is written by exactly one module and read by modules Bootstrap runs after it, so a null
 * means the order was broken.
 */
final class BootContext {

    // CoreModule
    LocalServer server;
    BetaAllowlist betaAllowlist;
    GlobalEventHandler events;
    HouseManager houses;
    BackupHooks backups;
    LastHouseStore lastHouses;

    // SessionModule
    PlayerProfiles profiles;
    com.mythicmc.sandboxmc.session.WelcomeStore welcome;
    // Owned by the plot boundary; here so autosave/shutdown can flush it.
    PlotInventories plotInventories;
    Skins skins;
    Mailbox mail;

    // SocialModule
    StarStore starStore;
    StarService stars;
    ScriptedBoards scriptedBoards;
    Board board;

    // EngineModule
    Engine engine;
    StatStore statStore;
    StatServiceImpl statService;
    FunctionStore functionStore;
    FunctionServiceImpl functionService;
    ScheduleStore scheduleStore;
    CinematicStore cinematicStore;
    ItemBehaviourStore itemBehaviours;
    CommandBehaviourStore commandBehaviours;
    BlockTriggerStore blockTriggers;
    DialogueStore dialogueStore;
    DialogueServiceImpl dialogues;
    GuiStore guiStore;
    ComponentStore componentStore;
    ParticleStore particleStore;
    ParticleServiceImpl particles;
    RegionServiceImpl regions;
    Presets presets;
    BlueprintStore blueprints;

    // WorldModule
    DecorationStore decorations;
    GeneratorStore generators;
    WorldStore worlds;
}
