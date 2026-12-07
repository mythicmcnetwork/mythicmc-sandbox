package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.BoardService;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.engine.EventCancel;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.engine.expr.ExprEval;
import com.mythicmc.sandboxmc.engine.trigger.CommandBehaviourRuntime;
import com.mythicmc.sandboxmc.npc.nav.NpcNav;
import com.mythicmc.sandboxmc.particle.ParticleSpecActions;
import com.mythicmc.sandboxmc.region.RegionProperty;
import com.mythicmc.sandboxmc.sound.TuneActions;
import com.mythicmc.sandboxmc.sound.TunePlayer;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.attribute.Attribute;
import net.minestom.server.instance.Weather;
import net.minestom.server.instance.block.Block;
import net.minestom.server.inventory.PlayerInventory;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.potion.Potion;
import net.minestom.server.potion.PotionEffect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import static com.mythicmc.sandboxmc.engine.ParamSpec.Coord.BLOCK_X;
import static com.mythicmc.sandboxmc.engine.ParamSpec.Coord.BLOCK_Y;
import static com.mythicmc.sandboxmc.engine.ParamSpec.Coord.BLOCK_Z;
import static com.mythicmc.sandboxmc.engine.ParamSpec.Coord.MAX_Y;
import static com.mythicmc.sandboxmc.engine.ParamSpec.Coord.MIN_Y;
import static com.mythicmc.sandboxmc.engine.ParamSpec.Coord.STAND_X;
import static com.mythicmc.sandboxmc.engine.ParamSpec.Coord.STAND_Y;
import static com.mythicmc.sandboxmc.engine.ParamSpec.Coord.STAND_Z;
import static com.mythicmc.sandboxmc.engine.action.Action.instance;
import static com.mythicmc.sandboxmc.engine.action.Action.label;
import static com.mythicmc.sandboxmc.engine.action.Action.npc;
import static com.mythicmc.sandboxmc.engine.action.Action.player;

/** Every built-in action, in the order the add-action picker lists them. */
public final class Actions {

    private static final Logger LOGGER = LoggerFactory.getLogger(Actions.class);

    /** forward/up inputs of launch are scaled by this. */
    private static final double LAUNCH_STRENGTH = 20.0;

    private Actions() {
    }

    public static void registerAll(Engine engine) {
        Action.Body tune = player((ctx, player, p) -> TunePlayer.play(player, TuneActions.fromParams(p)));
        List.of(
                new Action("send_message", "send-message-action.name", Material.PAPER,
                        () -> List.of(ParamSpec.text("text", label("send-message-action.param.text"),
                                label("send-message-action.param.text-default"))),
                        player((ctx, player, p) -> show(ctx, p, "text", player::sendMessage))),
                new Action("send_actionbar", "send-actionbar-action.name", Material.NAME_TAG,
                        () -> List.of(ParamSpec.text("text", label("send-actionbar-action.param.text"),
                                label("send-actionbar-action.param.text-default"))),
                        player((ctx, player, p) -> show(ctx, p, "text", player::sendActionBar))),
                new Action("send_title", "send-title-action.name", Material.OAK_SIGN, () -> List.of(
                        ParamSpec.str("title", label("send-title-action.param.title"),
                                label("send-title-action.param.title-default")),
                        ParamSpec.str("subtitle", label("send-title-action.param.subtitle"), ""),
                        ParamSpec.intg("fadeIn", label("send-title-action.param.fade-in"), 10),
                        ParamSpec.intg("stay", label("send-title-action.param.stay"), 40),
                        ParamSpec.intg("fadeOut", label("send-title-action.param.fade-out"), 10)),
                        player(Actions::sendTitle)),
                // Placeholders resolve once against the actor, so "%player_name% joined" reads the same for all.
                new Action("broadcast_house", "broadcast-house-action.display-name", Material.BELL,
                        () -> List.of(ParamSpec.text("text", label("broadcast-house-action.param.text"),
                                label("broadcast-house-action.text-default"))),
                        instance((ctx, instance, p) -> show(ctx, p, "text",
                                message -> instance.getPlayers().forEach(viewer -> viewer.sendMessage(message))))),
                new Action("run_command_player", "run-command-player-action.name", Material.COMMAND_BLOCK,
                        () -> List.of(ParamSpec.str("command", label("run-command-player-action.param.command"), "menu")),
                        player(Actions::runCommand)),
                new Action("teleport", "teleport-action.name", Material.ENDER_PEARL, () -> List.of(
                        ParamSpec.dbl("x", label("teleport-action.param.x"), 0.0).coord(STAND_X),
                        ParamSpec.dbl("y", label("teleport-action.param.y"), 64.0).coord(STAND_Y),
                        ParamSpec.dbl("z", label("teleport-action.param.z"), 0.0).coord(STAND_Z),
                        ParamSpec.dbl("yaw", label("teleport-action.param.yaw"), 0.0),
                        ParamSpec.dbl("pitch", label("teleport-action.param.pitch"), 0.0)),
                        player((ctx, player, p) -> player.teleport(new Pos(
                                Params.dbl(p, "x", 0.0), Params.dbl(p, "y", 64.0), Params.dbl(p, "z", 0.0),
                                (float) Params.dbl(p, "yaw", 0.0), (float) Params.dbl(p, "pitch", 0.0))))),
                new GiveItemAction(),
                // Legacy single-sound saves (top-level sound/volume/pitch) still play as a one-note tune.
                new Action("play_sound", "play-sound-action.name", Material.NOTE_BLOCK,
                        () -> List.of(ParamSpec.sound("sound", label("play-sound-action.param.sound"))), tune),
                new Action("set_gamemode", "set-gamemode-action.name", Material.DIAMOND_PICKAXE,
                        () -> List.of(ParamSpec.enom("mode", label("set-gamemode-action.param.mode"), "SURVIVAL",
                                List.of("SURVIVAL", "CREATIVE", "ADVENTURE", "SPECTATOR"))),
                        player((ctx, player, p) -> {
                            // Persists: only the trigger player or owner/trusted members, never a foreach bystander.
                            if (ctx.mayAffectTargetPersistentState()) {
                                player.setGameMode(GameMode.valueOf(Params.str(p, "mode", "SURVIVAL").toUpperCase()));
                            }
                        })),
                new Action("apply_effect", "apply-effect-action.display-name", Material.POTION, () -> List.of(
                        ParamSpec.str("effect", label("apply-effect-action.param.effect"), "minecraft:speed"),
                        ParamSpec.intg("duration", label("apply-effect-action.param.duration"), 200),
                        ParamSpec.intg("amplifier", label("apply-effect-action.param.amplifier"), 0)),
                        player((ctx, player, p) -> {
                            PotionEffect effect = PotionEffect.fromKey(Params.str(p, "effect", "minecraft:speed").trim());
                            if (effect != null) {
                                player.addEffect(new Potion(effect, Math.max(0, Params.intg(p, "amplifier", 0)),
                                        Math.max(0, Params.intg(p, "duration", 200))));
                            }
                        })),
                new Action("close_inventory", "close-inventory-action.display-name", Material.BARRIER, List::of,
                        player((ctx, player, p) -> player.closeInventory())),
                new Action("give_xp", "give-xp-action.display-name", Material.EXPERIENCE_BOTTLE,
                        () -> List.of(ParamSpec.intg("levels", label("give-xp-action.param.levels"), 1)),
                        player((ctx, player, p) -> player.setLevel(Math.max(0, player.getLevel() + Params.intg(p, "levels", 1))))),
                // relative adds the ticks to the current time; off sets it absolutely.
                new Action("set_time", "set-time-action.name", Material.CLOCK, () -> List.of(
                        ParamSpec.intg("ticks", label("set-time-action.param.ticks"), 1000),
                        ParamSpec.bool("relative", label("set-time-action.param.relative"), false)),
                        instance((ctx, instance, p) -> {
                            long ticks = Params.intg(p, "ticks", 1000);
                            instance.setTime(Params.bool(p, "relative", false) ? instance.getTime() + ticks : ticks);
                        })),
                new Action("set_weather", "set-weather-action.name", Material.WATER_BUCKET, () -> List.of(
                        ParamSpec.enom("weather", label("set-weather-action.param.weather"), "CLEAR",
                                List.of("CLEAR", "RAIN", "THUNDER")),
                        ParamSpec.intg("transition", label("set-weather-action.param.transition"), 0)),
                        instance((ctx, instance, p) -> instance.setWeather(
                                switch (Params.str(p, "weather", "CLEAR").trim().toUpperCase()) {
                                    case "RAIN" -> Weather.RAIN;
                                    case "THUNDER" -> Weather.THUNDER;
                                    default -> Weather.CLEAR;
                                }, Math.max(0, Params.intg(p, "transition", 0))))),
                new Action("set_block", "set-block-action.name", Material.GRASS_BLOCK, () -> List.of(
                        ParamSpec.intg("x", label("set-block-action.param.x"), 0).coord(BLOCK_X),
                        ParamSpec.intg("y", label("set-block-action.param.y"), 64).coord(BLOCK_Y),
                        ParamSpec.intg("z", label("set-block-action.param.z"), 0).coord(BLOCK_Z),
                        ParamSpec.material("block", label("set-block-action.param.block"), "minecraft:stone")),
                        instance((ctx, instance, p) -> {
                            Block block = Block.fromKey(Params.str(p, "block", "minecraft:stone"));
                            if (block != null) {
                                instance.setBlock(Params.intg(p, "x", 0), Params.intg(p, "y", 64), Params.intg(p, "z", 0), block);
                            }
                        })),
                // A mine reset: refills the rows with a pattern and lifts everyone inside onto the top. The fill runs
                // over the next ticks, see RegionReset.
                new Action("reset_region", "reset-region-action.name", Material.TNT, () -> List.of(
                        ParamSpec.str("region", label("reset-region-action.param.region"), "mine"),
                        ParamSpec.text("pattern", label("reset-region-action.param.pattern"), "90%stone,10%coal_ore"),
                        ParamSpec.intg("from_y", label("reset-region-action.param.from-y"), -64).coord(MIN_Y),
                        ParamSpec.intg("to_y", label("reset-region-action.param.to-y"), 320).coord(MAX_Y)),
                        (ctx, p) -> ctx.regions().reset(ctx.house(), Params.str(p, "region", "mine"),
                                Params.str(p, "pattern", "stone"), Params.intg(p, "from_y", -64), Params.intg(p, "to_y", 320))),
                // Lasts until the sandbox unloads and is never saved; "saved" returns to the editor's value.
                new Action("set_region_property", "set-region-property-action.name", Material.COMPARATOR, () -> List.of(
                        ParamSpec.str("region", label("set-region-property-action.param.region"), "arena"),
                        ParamSpec.enom("property", label("set-region-property-action.param.property"),
                                RegionProperty.PVP.id(), RegionProperty.ids()),
                        ParamSpec.str("value", label("set-region-property-action.param.value"), "on")),
                        (ctx, p) -> ctx.regions().setLiveProperty(ctx.house(), ctx.resolve(Params.str(p, "region", "arena")),
                                Params.str(p, "property", RegionProperty.PVP.id()), ctx.resolve(Params.str(p, "value", "on")))),
                // Stops the event that fired the behaviour: the hit, the break, the drop. Only region events carry one.
                new Action("cancel_event", "cancel-event-action.name", Material.STRUCTURE_VOID, List::of, (ctx, p) -> {
                    if (!(ctx.data(EventCancel.KEY) instanceof EventCancel cancel)) {
                        throw new IllegalStateException("cancel_event: this behaviour's trigger has nothing to cancel");
                    }
                    cancel.cancel();
                }),
                // amount -1 heals to full; positive adds half-hearts, capped at max health.
                new Action("heal", "heal-action.display-name", Material.GOLDEN_APPLE,
                        () -> List.of(ParamSpec.dbl("amount", label("heal-action.param.amount"), -1)),
                        player((ctx, player, p) -> {
                            float max = (float) player.getAttributeValue(Attribute.MAX_HEALTH);
                            double amount = Params.dbl(p, "amount", -1);
                            player.setHealth(amount < 0 ? max : (float) Math.min(player.getHealth() + amount, max));
                        })),
                new Action("feed", "feed-action.display-name", Material.COOKED_BEEF,
                        () -> List.of(ParamSpec.intg("food", label("feed-action.param.food"), 20)),
                        player((ctx, player, p) -> player.setFood(Math.max(0, Math.min(20, Params.intg(p, "food", 20)))))),
                new Action("remove_item", "remove-item-action.name", Material.HOPPER, () -> List.of(
                        ParamSpec.material("material", label("remove-item-action.param.material"), "minecraft:diamond"),
                        ParamSpec.intg("amount", label("remove-item-action.param.amount"), 1)),
                        player(Actions::removeItem)),
                new Action("clear_effects", "clear-effects-action.display-name", Material.MILK_BUCKET, List::of,
                        player((ctx, player, p) -> player.clearEffects())),
                new Action("clear_inventory", "clear-inventory-action.display-name", Material.BUCKET, List::of,
                        player((ctx, player, p) -> {
                            // Persists: only the trigger player or owner/trusted members, never a foreach bystander.
                            if (ctx.mayAffectTargetPersistentState()) {
                                player.getInventory().clear();
                            }
                        })),
                new Action("launch", "launch-action.display-name", Material.FIREWORK_ROCKET, () -> List.of(
                        ParamSpec.dbl("forward", label("launch-action.param.forward"), 0),
                        ParamSpec.dbl("up", label("launch-action.param.up"), 1.0)),
                        player((ctx, player, p) -> {
                            double up = Params.dbl(p, "up", 1.0);
                            player.setVelocity(player.getPosition().direction()
                                    .mul(Params.dbl(p, "forward", 0) * LAUNCH_STRENGTH)
                                    .withY(y -> y + up * LAUNCH_STRENGTH));
                        })),
                // NPC movement only records the intent; the NPC's next tick paths under the budget in npc.nav.NpcNav.
                new Action("npc_walk_to", "npc-walk-to-action.display-name", Material.LEATHER_BOOTS, () -> List.of(
                        ParamSpec.enom("target", label("npc-walk-to-action.param.target"), "point", List.of("point", "player")),
                        ParamSpec.dbl("x", label("npc-walk-to-action.param.x"), 0.0).coord(STAND_X),
                        ParamSpec.dbl("y", label("npc-walk-to-action.param.y"), 64.0).coord(STAND_Y),
                        ParamSpec.dbl("z", label("npc-walk-to-action.param.z"), 0.0).coord(STAND_Z),
                        ParamSpec.bool("follow", label("npc-walk-to-action.param.follow"), false),
                        ParamSpec.dbl("speed", label("npc-walk-to-action.param.speed"), 1.0),
                        ParamSpec.dbl("stop_distance", label("npc-walk-to-action.param.stop-distance"), 1.5)),
                        npc((ctx, npc, p) -> {
                            double speed = Params.dbl(p, "speed", 1.0);
                            double stopDistance = Params.dbl(p, "stop_distance", 1.5);
                            if (!"player".equals(Params.str(p, "target", "point"))) {
                                npc.nav().walkTo(xyz(p), speed, stopDistance);
                            } else if (ctx.player() != null) { // a global fire (interval, on_spawn) has nobody to walk to
                                npc.nav().walkTo(ctx.player(), Params.bool(p, "follow", false), speed, stopDistance);
                            }
                        })),
                // The centre defaults to where the NPC stands; runs until another movement action replaces it.
                new Action("npc_wander", "npc-wander-action.display-name", Material.GRASS_BLOCK, () -> List.of(
                        ParamSpec.dbl("radius", label("npc-wander-action.param.radius"), 8.0),
                        ParamSpec.bool("here", label("npc-wander-action.param.here"), true),
                        ParamSpec.dbl("x", label("npc-wander-action.param.x"), 0.0).coord(STAND_X),
                        ParamSpec.dbl("y", label("npc-wander-action.param.y"), 64.0).coord(STAND_Y),
                        ParamSpec.dbl("z", label("npc-wander-action.param.z"), 0.0).coord(STAND_Z),
                        ParamSpec.dbl("speed", label("npc-wander-action.param.speed"), 0.6)),
                        npc((ctx, npc, p) -> npc.nav().wander(Params.bool(p, "here", true) ? npc.groundPosition() : xyz(p),
                                Params.dbl(p, "radius", 8.0), Params.dbl(p, "speed", 0.6)))),
                // Route is "x,y,z; x,y,z; ..." through the placeholder pass. loop walks 1-2-3-1-2-3, off ping-pongs;
                // fewer than two waypoints is ignored.
                new Action("npc_patrol", "npc-patrol-action.display-name", Material.OAK_SIGN, () -> List.of(
                        ParamSpec.str("route", label("npc-patrol-action.param.route"), ""),
                        ParamSpec.bool("loop", label("npc-patrol-action.param.loop"), true),
                        ParamSpec.dbl("speed", label("npc-patrol-action.param.speed"), 1.0)),
                        npc((ctx, npc, p) -> npc.nav().patrol(NpcNav.parseRoute(ctx.resolve(Params.str(p, "route", ""))),
                                !Params.bool(p, "loop", true), Params.dbl(p, "speed", 1.0)))),
                new Action("npc_stop_moving", "npc-stop-moving-action.display-name", Material.BARRIER, List::of,
                        npc((ctx, npc, p) -> npc.stopMoving())),
                // The trail is stored inline and scoped to this house world; a legacy effect-only save still resolves
                // through the catalog.
                new Action("set_trail", "set-trail-action.name", Material.LEAD,
                        () -> List.of(ParamSpec.particle("particle", label("set-trail-action.param.particle"))),
                        player((ctx, player, p) -> ctx.particles().setTrailSpec(player.getUuid(),
                                ParticleSpecActions.toParams(ParticleSpecActions.fromParams(p)), instanceId(ctx)))),
                new Action("clear_trail", "clear-trail-action.display-name", Material.BARRIER, List::of,
                        player((ctx, player, p) -> ctx.particles().clearTrail(player.getUuid()))),
                // No params: the tune is composed in the Sound Studio and inserted as a preset.
                new Action(TuneActions.TYPE, "play-tune-action.name", Material.JUKEBOX, List::of, tune),
                // Sneaking skips it; a player already in a cinematic is restored first, so two can't stack.
                new Action("play_cinematic", "play-cinematic-action.display-name", Material.FILLED_MAP,
                        () -> List.of(ParamSpec.cinematic("cinematic", label("play-cinematic-action.param.cinematic"))),
                        player((ctx, player, p) -> {
                            // A cinematic takes the camera, so never run it on a foreach_player bystander.
                            if (ctx.house() != null && ctx.mayAffectTargetPersistentState()) {
                                ctx.cinematics().play(player.getUuid(), ctx.house(), Params.str(p, "cinematic", ""));
                            }
                        })),
                new Action("stop_cinematic", "stop-cinematic-action.name", Material.MAP, List::of,
                        player((ctx, player, p) -> ctx.cinematics().stop(player.getUuid()))),
                // Board text stays raw and resolves per viewer; only fire-scoped %var_x% expands now.
                new Action("set_scoreboard_title", "set-scoreboard-title-action.name", Material.WRITTEN_BOOK,
                        () -> List.of(scopeParam(),
                                ParamSpec.text("title", label("set-scoreboard-title-action.param.title"), "")),
                        (ctx, p) -> boardText(ctx, p, "title", title ->
                                ctx.board().setTitle(playerId(ctx), instanceId(ctx), scope(p), title))),
                // A line past the end pads the gap with blanks, so a function can set lines in any order.
                new Action("set_scoreboard_line", "set-scoreboard-line-action.name", Material.DARK_OAK_SIGN,
                        () -> List.of(scopeParam(),
                                ParamSpec.intg("line", label("set-scoreboard-line-action.param.line"), 1),
                                ParamSpec.text("text", label("set-scoreboard-line-action.param.text"), "")),
                        (ctx, p) -> boardText(ctx, p, "text", text -> ctx.board().setLine(playerId(ctx), instanceId(ctx),
                                scope(p), Params.intg(p, "line", 1), text))),
                new Action("remove_scoreboard_line", "remove-scoreboard-line-action.name", Material.SHEARS,
                        () -> List.of(scopeParam(),
                                ParamSpec.intg("line", label("remove-scoreboard-line-action.param.line"), 1)),
                        (ctx, p) -> ctx.board().removeLine(playerId(ctx), instanceId(ctx), scope(p), Params.intg(p, "line", 1))),
                new Action("clear_scoreboard", "clear-scoreboard-action.display-name", Material.SPONGE,
                        () -> List.of(scopeParam()),
                        (ctx, p) -> ctx.board().clear(playerId(ctx), instanceId(ctx), scope(p))),
                // Hiding keeps the contents, so showing it again brings the same board back.
                new Action("show_scoreboard", "show-scoreboard-action.name", Material.SPYGLASS,
                        () -> List.of(scopeParam(),
                                ParamSpec.bool("shown", label("show-scoreboard-action.param.shown"), true)),
                        (ctx, p) -> ctx.board().setVisible(playerId(ctx), instanceId(ctx), scope(p), Params.bool(p, "shown", true))),
                // Player scope returns to the sandbox board; sandbox scope drops it until its board function runs again.
                new Action("reset_scoreboard", "reset-scoreboard-action.name", Material.RECOVERY_COMPASS,
                        () -> List.of(scopeParam()),
                        (ctx, p) -> ctx.board().reset(playerId(ctx), instanceId(ctx), scope(p))),
                new Action("set_stat", "set-stat-action.name", Material.REDSTONE,
                        () -> statParams("set-stat-action", "value", "0"),
                        player((ctx, player, p) -> stat(ctx, p, "value", "0", ctx.stats()::setStat))),
                new Action("add_stat", "add-stat-action.display-name", Material.REDSTONE_TORCH,
                        () -> statParams("add-stat-action", "amount", "1"),
                        player((ctx, player, p) -> stat(ctx, p, "amount", "1", ctx.stats()::addStat))),
                new Action("set_global_stat", "set-global-stat-action.name", Material.REPEATER,
                        () -> statParams("set-global-stat-action", "value", "0"),
                        (ctx, p) -> stat(ctx, p, "value", "0", ctx.stats()::setGlobalStat)),
                new Action("add_global_stat", "add-global-stat-action.display-name", Material.COMPARATOR,
                        () -> statParams("add-global-stat-action", "amount", "1"),
                        (ctx, p) -> stat(ctx, p, "amount", "1", ctx.stats()::addGlobalStat)),
                new SetVarAction(),
                new IfAction(),
                new RepeatAction(),
                new ForEachPlayerAction(),
                new DelayAction(),
                new StopAction(),
                new Action("call_function", "call-function-action.display-name", Material.WRITABLE_BOOK,
                        () -> List.of(ParamSpec.function("name", label("call-function-action.param.name"))),
                        (ctx, p) -> {
                            String name = Params.str(p, "name", "").trim();
                            if (!name.isEmpty()) {
                                ctx.functions().run(ctx.house(), name, ctx);
                            }
                        }),
                new OpenDialogueAction(),
                new Action("open_gui", "open-gui-action.display-name", Material.CHEST,
                        () -> List.of(ParamSpec.gui("gui", label("open-gui-action.param.gui"))),
                        player((ctx, player, p) -> {
                            String id = Params.str(p, "gui", "").trim();
                            if (!id.isEmpty()) {
                                ctx.gui().open(player, ctx.house(), id, ctx);
                            }
                        }))
        ).forEach(engine::registerAction);
    }

    /** Sends the rendered text unless the TextFilter blocked it. */
    private static void show(ActionContext ctx, JsonObject p, String key, Consumer<Component> send) {
        Component message = ctx.render(Params.str(p, key, ""));
        if (message != null) {
            send.accept(message);
        }
    }

    private static void sendTitle(ActionContext ctx, Player player, JsonObject p) {
        Title.Times times = Title.Times.times(ticks(Params.intg(p, "fadeIn", 10)), ticks(Params.intg(p, "stay", 40)),
                ticks(Params.intg(p, "fadeOut", 10)));
        Component title = ctx.render(Params.str(p, "title", ""));
        Component subtitle = ctx.render(Params.str(p, "subtitle", ""));
        if (title != null && subtitle != null) {
            player.showTitle(Title.title(title, subtitle, times));
        }
    }

    private static Duration ticks(int t) {
        return Duration.ofMillis(Math.max(0, t) * 50L);
    }

    /**
     * Runs only this sandbox's custom commands, and only as the owner: a registered server command from a script
     * would let a Scripting member make the owner run /invite, /restart or /admin. Never a bystander or visiting
     * staff, and a shared world has no owner. Shares the fire's budget, so a self-calling command stops at the cap.
     */
    private static void runCommand(ActionContext ctx, Player player, JsonObject p) {
        var house = ctx.house();
        if (house == null || !house.owner().equals(player.getUuid())) {
            return;
        }
        String command = ctx.resolve(Params.str(p, "command", "")).trim();
        command = command.startsWith("/") ? command.substring(1) : command;
        if (command.isEmpty()) {
            return;
        }
        String word = command.split("\\s+", 2)[0].toLowerCase();
        if (MinecraftServer.getCommandManager().commandExists(word) || !CommandBehaviourRuntime.runInside(ctx, command)) {
            Msg.cant(player, Strings.text("engine.action.run-command-player-action.refused",
                    "command", MiniText.escape(word)));
            LOGGER.info("run_command_player refused /{} in house {}#{}: not a custom command of this sandbox",
                    word, house.owner(), house.slot());
        }
    }

    private static void removeItem(ActionContext ctx, Player player, JsonObject p) {
        Material material = Material.fromKey(Params.str(p, "material", "minecraft:diamond"));
        if (material == null) {
            return;
        }
        int remaining = Math.max(0, Params.intg(p, "amount", 1));
        PlayerInventory inv = player.getInventory();
        for (int slot = 0; slot < inv.getSize() && remaining > 0; slot++) {
            ItemStack stack = inv.getItemStack(slot);
            if (stack.isAir() || stack.material() != material) {
                continue;
            }
            int take = Math.min(remaining, stack.amount());
            remaining -= take;
            inv.setItemStack(slot, take == stack.amount() ? ItemStack.AIR : stack.withAmount(stack.amount() - take));
        }
    }

    private static Pos xyz(JsonObject p) {
        return new Pos(Params.dbl(p, "x", 0.0), Params.dbl(p, "y", 64.0), Params.dbl(p, "z", 0.0));
    }

    private interface StatWrite {
        void apply(ActionContext ctx, String key, double value);
    }

    private static List<ParamSpec> statParams(String action, String valueKey, String def) {
        return List.of(ParamSpec.stat("key", label(action + ".param.key")),
                ParamSpec.expr(valueKey, label(action + ".param." + valueKey), def));
    }

    private static void stat(ActionContext ctx, JsonObject p, String valueKey, String def, StatWrite write) {
        String key = Params.str(p, "key", "").trim();
        if (!key.isEmpty()) {
            write.apply(ctx, key, ExprEval.number(Params.str(p, valueKey, def), ctx::resolve));
        }
    }

    private static ParamSpec scopeParam() {
        return ParamSpec.enom("scope", label("board-actions.param.scope"), "player", List.of("player", "sandbox"));
    }

    private static BoardService.Scope scope(JsonObject p) {
        return BoardService.Scope.of(Params.str(p, "scope", "player"));
    }

    private static UUID playerId(ActionContext ctx) {
        return ctx.player() == null ? null : ctx.player().getUuid();
    }

    private static UUID instanceId(ActionContext ctx) {
        return ctx.instance() == null ? null : ctx.instance().getUuid();
    }

    /** Null (skipped) when the TextFilter blocks it. */
    private static void boardText(ActionContext ctx, JsonObject p, String key, Consumer<String> set) {
        String text = ctx.expandVarsShown(Params.str(p, key, ""));
        if (text != null) {
            set.accept(text);
        }
    }
}
