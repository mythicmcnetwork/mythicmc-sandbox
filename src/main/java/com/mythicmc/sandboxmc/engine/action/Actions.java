package com.mythicmc.sandboxmc.engine.action;

import com.mythicmc.sandboxmc.engine.Engine;

public final class Actions {

    private Actions() {
    }

    public static void registerAll(Engine engine) {
        engine.registerAction(new SendMessageAction());
        engine.registerAction(new SendActionbarAction());
        engine.registerAction(new SendTitleAction());
        engine.registerAction(new BroadcastHouseAction());

        engine.registerAction(new RunCommandPlayerAction());

        engine.registerAction(new TeleportAction());
        engine.registerAction(new GiveItemAction());
        engine.registerAction(new PlaySoundAction());
        engine.registerAction(new SetGamemodeAction());
        engine.registerAction(new ApplyEffectAction());
        engine.registerAction(new CloseInventoryAction());
        engine.registerAction(new GiveXpAction());
        engine.registerAction(new SetTimeAction());
        engine.registerAction(new SetWeatherAction());
        engine.registerAction(new SetBlockAction());
        engine.registerAction(new ResetRegionAction());
        engine.registerAction(new SetRegionPropertyAction());
        engine.registerAction(new CancelEventAction());
        engine.registerAction(new HealAction());
        engine.registerAction(new FeedAction());
        engine.registerAction(new RemoveItemAction());
        engine.registerAction(new ClearEffectsAction());
        engine.registerAction(new ClearInventoryAction());
        engine.registerAction(new LaunchAction());

        // NPC pathfinding; budget in npc.nav.NpcNav.
        engine.registerAction(new NpcWalkToAction());
        engine.registerAction(new NpcWanderAction());
        engine.registerAction(new NpcPatrolAction());
        engine.registerAction(new NpcStopMovingAction());

        engine.registerAction(new SetTrailAction());
        engine.registerAction(new ClearTrailAction());

        engine.registerAction(new PlayTuneAction());

        engine.registerAction(new PlayCinematicAction());
        engine.registerAction(new StopCinematicAction());

        engine.registerAction(new SetScoreboardTitleAction());
        engine.registerAction(new SetScoreboardLineAction());
        engine.registerAction(new RemoveScoreboardLineAction());
        engine.registerAction(new ClearScoreboardAction());
        engine.registerAction(new ShowScoreboardAction());
        engine.registerAction(new ResetScoreboardAction());

        engine.registerAction(new SetStatAction());
        engine.registerAction(new AddStatAction());
        engine.registerAction(new SetGlobalStatAction());
        engine.registerAction(new AddGlobalStatAction());
        engine.registerAction(new SetVarAction());

        engine.registerAction(new IfAction());
        engine.registerAction(new RepeatAction());
        engine.registerAction(new ForEachPlayerAction());
        engine.registerAction(new DelayAction());
        engine.registerAction(new StopAction());

        engine.registerAction(new CallFunctionAction());
        engine.registerAction(new OpenDialogueAction());
        engine.registerAction(new OpenGuiAction());
    }
}
