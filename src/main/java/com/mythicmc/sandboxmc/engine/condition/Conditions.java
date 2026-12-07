package com.mythicmc.sandboxmc.engine.condition;

import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.region.Region;
import com.mythicmc.sandboxmc.region.RegionProperty;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.potion.PotionEffect;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import static com.mythicmc.sandboxmc.engine.condition.Condition.instance;
import static com.mythicmc.sandboxmc.engine.condition.Condition.key;
import static com.mythicmc.sandboxmc.engine.condition.Condition.label;
import static com.mythicmc.sandboxmc.engine.condition.Condition.player;

/** Every built-in condition, in the order the add-condition picker lists them. */
public final class Conditions {

    private static final List<String> OPS = List.of(">=", ">", "<=", "<", "==", "!=");
    private static final double EPSILON = 1.0e-9;
    /** Time of day is 0-23999 ticks: 0 sunrise, 6000 noon, 12000 sunset, 18000 midnight. */
    private static final long DAY = 24000L;
    private static final long NIGHT_START = 13000L;

    private Conditions() {
    }

    public static void registerAll(Engine engine) {
        List<String> capabilities = Arrays.stream(Capability.values()).map(Enum::name).toList();
        List.of(
                new ExpressionCondition(),
                new Condition("stat_compare", "stat-compare-condition.name", Material.COMPARATOR,
                        () -> compareParams("stat-compare-condition"),
                        key((ctx, key, p) -> ctx.player() != null
                                && compare(ctx.stats().getStat(ctx, key, 0), Params.str(p, "op", ">="), Params.dbl(p, "value", 0)))),
                new Condition("global_stat_compare", "global-stat-compare-condition.name", Material.REPEATER,
                        () -> compareParams("global-stat-compare-condition"),
                        key((ctx, key, p) ->
                                compare(ctx.stats().getGlobalStat(ctx, key, 0), Params.str(p, "op", ">="), Params.dbl(p, "value", 0)))),
                // Both sides resolve; numbers compare numerically, anything else as case-insensitive text.
                new Condition("placeholder_compare", "placeholder-compare-condition.name", Material.PAPER, () -> List.of(
                        ParamSpec.str("placeholder", label("placeholder-compare-condition.param.placeholder"), "%player_name%"),
                        ParamSpec.enom("op", label("placeholder-compare-condition.param.op"), "==", OPS),
                        ParamSpec.str("value", label("placeholder-compare-condition.param.value"), "")), (ctx, p) -> {
                    String placeholder = Params.str(p, "placeholder", "");
                    if (placeholder.isBlank()) {
                        return false;
                    }
                    String op = Params.str(p, "op", "==");
                    String left = ctx.resolve(placeholder).trim();
                    String right = ctx.resolve(Params.str(p, "value", "")).trim();
                    Double l = number(left);
                    Double r = number(right);
                    return l != null && r != null ? compare(l, op, r) : compare(left.compareToIgnoreCase(right), op, 0);
                }),
                new Condition("has_permission", "has-permission-condition.name", Material.IRON_DOOR,
                        () -> List.of(ParamSpec.enom("node", label("has-permission-condition.param.node"),
                                capabilities.get(0), capabilities)),
                        player((ctx, player, p) -> {
                            String node = Params.str(p, "node", "");
                            return Arrays.stream(Capability.values()).anyMatch(c -> c.name().equals(node) && Access.can(player, c));
                        })),
                new Condition("is_owner", "is-owner-condition.name", Material.PLAYER_HEAD, List::of,
                        player((ctx, player, p) -> ctx.roles().isOwner(ctx.house(), player.getUuid()))),
                new Condition("in_gamemode", "in-gamemode-condition.name", Material.COMMAND_BLOCK,
                        () -> List.of(ParamSpec.enom("mode", label("in-gamemode-condition.param.mode"), "SURVIVAL",
                                List.of("SURVIVAL", "CREATIVE", "ADVENTURE", "SPECTATOR"))),
                        player((ctx, player, p) -> player.getGameMode().name().equals(Params.str(p, "mode", "SURVIVAL")))),
                new Condition("is_sneaking", "is-sneaking-condition.name", Material.LEATHER_BOOTS, List::of,
                        player((ctx, player, p) -> player.isSneaking())),
                new Condition("health_at_least", "health-at-least-condition.name", Material.GOLDEN_APPLE,
                        () -> List.of(ParamSpec.dbl("health", label("health-at-least-condition.param.health"), 20)),
                        player((ctx, player, p) -> player.getHealth() >= Params.dbl(p, "health", 20))),
                new Condition("food_at_least", "food-at-least-condition.name", Material.BREAD,
                        () -> List.of(ParamSpec.intg("food", label("food-at-least-condition.param.food"), 20)),
                        player((ctx, player, p) -> player.getFood() >= Params.intg(p, "food", 20))),
                new Condition("in_region", "in-region-condition.name", Material.FILLED_MAP,
                        () -> List.of(ParamSpec.str("region", label("in-region-condition.param.region"), "")),
                        player((ctx, player, p) -> {
                            String region = Params.str(p, "region", "");
                            return !region.isBlank() && ctx.regions().inRegion(ctx.house(), player.getPosition(), region);
                        })),
                // Whether one region's property is in force at a value ("default" matches unset), live values included.
                new Condition("region_property", "region-property-condition.name", Material.COMPARATOR, () -> List.of(
                        ParamSpec.str("region", label("region-property-condition.param.region"), "arena"),
                        ParamSpec.enom("property", label("region-property-condition.param.property"),
                                RegionProperty.PVP.id(), RegionProperty.ids()),
                        ParamSpec.str("value", label("region-property-condition.param.value"), "on")), (ctx, p) -> {
                    String propertyId = Params.str(p, "property", RegionProperty.PVP.id());
                    String actual = ctx.regions().property(ctx.house(), ctx.resolve(Params.str(p, "region", "arena")), propertyId);
                    String wanted = ctx.resolve(Params.str(p, "value", "on")).trim();
                    if (wanted.equalsIgnoreCase(Region.LIVE_DEFAULT)) {
                        return actual == null;
                    }
                    RegionProperty property = RegionProperty.byId(propertyId);
                    return actual != null && property != null && actual.equals(property.normalize(wanted));
                }),
                new Condition("random_chance", "random-chance-condition.name", Material.RABBIT_FOOT,
                        () -> List.of(ParamSpec.dbl("percent", label("random-chance-condition.param.percent"), 50)),
                        (ctx, p) -> ThreadLocalRandom.current().nextDouble(100.0) < Params.dbl(p, "percent", 50)),
                new Condition("time_of_day", "time-of-day-condition.name", Material.CLOCK, () -> List.of(
                        ParamSpec.enom("op", label("time-of-day-condition.param.op"), ">=", OPS),
                        ParamSpec.intg("ticks", label("time-of-day-condition.param.ticks"), 6000)),
                        instance((ctx, instance, p) -> compare(Math.floorMod(instance.getTime(), DAY),
                                Params.str(p, "op", ">="), Params.intg(p, "ticks", 6000)))),
                new Condition("world_is_day", "world-is-day-condition.name", Material.DAYLIGHT_DETECTOR, List::of,
                        instance((ctx, instance, p) -> Math.floorMod(instance.getTime(), DAY) < NIGHT_START)),
                new Condition("has_item", "has-item-condition.name", Material.CHEST, () -> List.of(
                        ParamSpec.material("material", label("has-item-condition.param.material"), "minecraft:diamond"),
                        ParamSpec.intg("amount", label("has-item-condition.param.amount"), 1)),
                        player((ctx, player, p) -> {
                            Material material = Material.fromKey(Params.str(p, "material", "minecraft:diamond"));
                            return material != null && Arrays.stream(player.getInventory().getItemStacks())
                                    .filter(stack -> !stack.isAir() && stack.material() == material)
                                    .mapToInt(ItemStack::amount).sum() >= Params.intg(p, "amount", 1);
                        })),
                new Condition("stat_between", "stat-between-condition.name", Material.REPEATER, () -> List.of(
                        ParamSpec.stat("key", label("stat-between-condition.param.key")),
                        ParamSpec.dbl("min", label("stat-between-condition.param.min"), 0),
                        ParamSpec.dbl("max", label("stat-between-condition.param.max"), 100),
                        ParamSpec.bool("inclusive", label("stat-between-condition.param.inclusive"), true)),
                        key((ctx, key, p) -> {
                            if (ctx.player() == null) {
                                return false;
                            }
                            double value = ctx.stats().getStat(ctx, key, 0);
                            double min = Params.dbl(p, "min", 0);
                            double max = Params.dbl(p, "max", 100);
                            return Params.bool(p, "inclusive", true) ? value >= min && value <= max : value > min && value < max;
                        })),
                // A NaN default tells an absent key apart from any stored value, even 0.
                new Condition("has_stat", "has-stat-condition.name", Material.NAME_TAG,
                        () -> List.of(ParamSpec.stat("key", label("has-stat-condition.param.key"))),
                        key((ctx, key, p) -> ctx.player() != null && !Double.isNaN(ctx.stats().getStat(ctx, key, Double.NaN)))),
                // Main hand only; has_item scans the whole inventory.
                new Condition("holding_item", "holding-item-condition.name", Material.WOODEN_SWORD, () -> List.of(
                        ParamSpec.material("material", label("holding-item-condition.param.material"), "minecraft:diamond"),
                        ParamSpec.intg("amount", label("holding-item-condition.param.amount"), 1)),
                        player((ctx, player, p) -> {
                            Material material = Material.fromKey(Params.str(p, "material", "minecraft:diamond"));
                            ItemStack hand = player.getItemInMainHand();
                            return material != null && !hand.isAir() && hand.material() == material
                                    && hand.amount() >= Params.intg(p, "amount", 1);
                        })),
                new Condition("near_player", "near-player-condition.name", Material.PLAYER_HEAD, () -> List.of(
                        ParamSpec.dbl("range", label("near-player-condition.param.range"), 5),
                        ParamSpec.intg("count", label("near-player-condition.param.count"), 1)),
                        player((ctx, player, p) -> {
                            double range = Params.dbl(p, "range", 5);
                            return ctx.instance() != null && ctx.instance().getPlayers().stream()
                                    .filter(other -> other != player
                                            && other.getPosition().distanceSquared(player.getPosition()) <= range * range)
                                    .count() >= Math.max(1, Params.intg(p, "count", 1));
                        })),
                new Condition("is_raining", "is-raining-condition.name", Material.WATER_BUCKET, List::of,
                        instance((ctx, instance, p) -> instance.getWeather().isRaining())),
                new Condition("has_effect", "has-effect-condition.name", Material.SPLASH_POTION,
                        () -> List.of(ParamSpec.str("effect", label("has-effect-condition.param.effect"), "minecraft:speed")),
                        player((ctx, player, p) -> {
                            PotionEffect effect = PotionEffect.fromKey(Params.str(p, "effect", "minecraft:speed").trim());
                            return effect != null && player.hasEffect(effect);
                        })),
                new Condition("in_dialogue", "in-dialogue-condition.name", Material.OAK_HANGING_SIGN, List::of,
                        player((ctx, player, p) -> ctx.dialogue().isOpen(player)))
        ).forEach(engine::registerCondition);
    }

    private static List<ParamSpec> compareParams(String condition) {
        return List.of(ParamSpec.stat("key", label(condition + ".param.key")),
                ParamSpec.enom("op", label(condition + ".param.op"), ">=", OPS),
                ParamSpec.dbl("value", label(condition + ".param.value"), 0));
    }

    /** Equality uses a tiny epsilon so 5.0 == 5 matches despite float drift. An unknown symbol is ==. */
    private static boolean compare(double left, String op, double right) {
        return switch (op) {
            case ">=" -> left >= right - EPSILON;
            case ">" -> left > right;
            case "<=" -> left <= right + EPSILON;
            case "<" -> left < right;
            case "!=" -> Math.abs(left - right) > EPSILON;
            default -> Math.abs(left - right) <= EPSILON;
        };
    }

    private static Double number(String s) {
        try {
            return s.isBlank() ? null : Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
