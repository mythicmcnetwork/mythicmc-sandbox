package com.mythicmc.sandboxmc.boot;

import com.mythicmc.sandboxmc.core.gui.signui.SignUxListener;
import com.mythicmc.sandboxmc.core.input.PlayerInput;
import com.mythicmc.sandboxmc.bounds.WorldBoundsService;
import com.mythicmc.sandboxmc.build.mode.BuildMode;
import com.mythicmc.sandboxmc.chat.ChatInput;
import com.mythicmc.sandboxmc.container.Containers;
import com.mythicmc.sandboxmc.recipe.Campfires;
import com.mythicmc.sandboxmc.recipe.Furnaces;
import com.mythicmc.sandboxmc.decoration.HangingInteraction;
import com.mythicmc.sandboxmc.decoration.HangingPlacement;
import com.mythicmc.sandboxmc.hologram.HologramListener;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.menu.MenuManager;
import com.mythicmc.sandboxmc.moderation.TextFilter;
import com.mythicmc.sandboxmc.npc.EntityPickup;
import com.mythicmc.sandboxmc.npc.NpcListener;
import com.mythicmc.sandboxmc.session.ArmorEquipSound;
import com.mythicmc.sandboxmc.session.ElytraGuard;
import com.mythicmc.sandboxmc.session.FireworkBoost;
import com.mythicmc.sandboxmc.session.FlightSpeedGuard;
import com.mythicmc.sandboxmc.session.GameRuleService;
import com.mythicmc.sandboxmc.session.PvpService;
import com.mythicmc.sandboxmc.session.SandboxHotbar;
import com.mythicmc.sandboxmc.session.Vanish;
import com.mythicmc.sandboxmc.session.VisitGuard;
import com.mythicmc.sandboxmc.sign.PlacedSigns;
import com.mythicmc.sandboxmc.sign.SignInput;

/**
 * install runs before BlockModule's vanilla rules; installBuildTools after, since Build Mode tools sit
 * on the placement rules.
 */
final class InteractionModule {

    private InteractionModule() {
    }

    static void install(BootContext ctx) {
        TextFilter.load();
        // playerField is ignored: there is no per-field scoring. The blocked-word tier runs on
        // every field.
        PlayerInput.setGate((player, text, surface, playerField) -> TextFilter.rejectIfBlocked(player, text));
        // Core's sign listener replaces Minestom's sign packet handler; without this hand-off
        // SignInput never sees its packet.
        SignUxListener.setFallback(SignInput::handle);
        MenuManager.register();
        SignInput.register();
        PlacedSigns.register();
        ChatInput.register();
        NpcListener.register();
        HologramListener.register();
        EntityPickup.register();
        WorldBoundsService.register();
        WorldBoundsService.setVoidRespawn(instance -> {
            House house = ctx.houses.byInstance(instance);
            return house != null ? house.visitorSpawn() : null;
        });
        SandboxHotbar.register();
        VisitGuard.register();
        // Flight speed throttles chunk loading: faster flight pulls chunks through generation faster
        // on one shared tick. Holds vanilla speed against Axiom and gamemode resets.
        FlightSpeedGuard.register();
        // Minestom never suspends fly while gliding nor re-checks the elytra is worn. See ElytraGuard.
        ElytraGuard.register();
        // Minestom ships no rocket entity or use behaviour.
        FireworkBoost.register();
        ArmorEquipSound.register();
        Containers.register(ctx.houses);
        // Furnaces open through Containers and cook through their block handler. Both handlers register
        // before BlockModule's BlockEntityVisibility, which only fills in blocks nobody claimed.
        Furnaces.register(ctx.houses);
        Campfires.register(ctx.events);
        GameRuleService.register(ctx.events, ctx.houses);
        PvpService.register(ctx.events, ctx.houses);
        // Containment on world crossing is registered earlier in SessionModule, so the mode
        // GameRuleService applies below sticks.
    }

    /**
     * Registered after the vanilla block rules: HangingPlacement stands down when a door/chest/jukebox
     * handler already claimed the click.
     */
    static void installDecorations() {
        HangingPlacement.register();
        HangingInteraction.register();
    }

    static void installBuildTools(BootContext ctx) {
        com.mythicmc.sandboxmc.build.menu.history.HistoryMenu.auditButton = (instance, menu) -> {
            House house = ctx.houses.byInstance(instance);
            return house == null ? null : new com.mythicmc.sandboxmc.audit.AuditMenu(house, p -> menu.reload().display(p));
        };
        BuildMode.registerAll(ctx.houses, ctx.board);
        Vanish.register(ctx.events);
    }
}
