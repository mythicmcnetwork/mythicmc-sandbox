package com.mythicmc.sandboxmc.session;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.bounds.BoundedInstanceContainer;
import com.mythicmc.sandboxmc.house.GameRule;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.region.RegionEnforcement;
import com.mythicmc.sandboxmc.region.RegionProperty;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.attribute.Attribute;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.entity.EntityDamageEvent;
import net.minestom.server.event.instance.AddEntityToInstanceEvent;
import net.minestom.server.event.instance.InstanceTickEvent;
import net.minestom.server.instance.Weather;
import org.everbuild.blocksandstuff.fluids.MinestomFluids;

import java.time.Duration;

/**
 * Enforces each house's GameRules: on entry (guests get the default gamemode, builders keep theirs;
 * health/food topped up; flight per Capability.FLIGHT), fall damage (a region's Fall Damage wins over the rule), and world rules via
 * applyWorld. Guest/builder comes from Capability.BUILD through Access, so admin mode counts as
 * builder and /visitormode as guest.
 */
public final class GameRuleService {

    private static boolean registered = false;

    // This Minestom build has no hunger tick or damage-over-time, so a slow shared loop applies the
    // drains: ~40s from full to empty or death.
    private static final long DRAIN_SECONDS = 2;
    private static final float HEALTH_DRAIN = 1.0f; // half a heart per tick
    // The same loop heals when LOSE_HEALTH is off: Minestom has no natural regeneration, so damage
    // would otherwise follow the player forever.
    private static final float HEALTH_REGEN = 1.0f;
    private static final int MAX_FOOD = 20;

    private GameRuleService() {
    }

    public static void register(GlobalEventHandler events, HouseManager houses) {
        if (registered) {
            return;
        }
        registered = true;

        // Next tick so the player is fully in the instance before we touch their gamemode.
        events.addListener(AddEntityToInstanceEvent.class, event -> {
            if (!(event.getEntity() instanceof Player player)) {
                return;
            }
            House house = houses.byInstance(event.getInstance());
            if (house == null) {
                // Not a house: nothing drains or heals here, so hand them a clean slate or survival
                // damage follows them around.
                player.scheduler().scheduleNextTick(() -> {
                    player.setHealth((float) player.getAttributeValue(Attribute.MAX_HEALTH));
                    player.setFood(MAX_FOOD);
                });
                return;
            }
            player.scheduler().scheduleNextTick(() -> {
                applyToPlayer(player, house);
                applyWorld(house);
            });
        });

        // Fluids self-schedule on the instance tick regardless of doBlockUpdates, so freezing them
        // means dropping the instance's pending fluid updates each tick. Neighbour updates are handled
        // by the container forcing doBlockUpdates=false and random ticks by block/RandomTickGate.
        events.addListener(InstanceTickEvent.class, event -> {
            if (event.getInstance() instanceof BoundedInstanceContainer bic && !bic.isBlockUpdatesEnabled()) {
                MinestomFluids.INSTANCE.getUPDATES().remove(bic);
            }
        });

        events.addListener(EntityDamageEvent.class, event -> {
            if (!(event.getEntity() instanceof Player player) || !isFallDamage(event)) {
                return;
            }
            House house = houses.byInstance(player.getInstance());
            if (house == null) {
                return;
            }
            Boolean region = RegionEnforcement.toggleAt(player, player.getPosition(), RegionProperty.FALL_DAMAGE);
            if (!(region != null ? region : house.gameRules().enabled(GameRule.FALL_DAMAGE))) {
                event.setCancelled(true);
            }
        });

        MinecraftServer.getSchedulerManager().buildTask(() -> {
            for (Player player : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                House house = houses.byInstance(player.getInstance());
                if (house == null) {
                    continue;
                }
                // Creative and spectator are immune to hunger and damage in vanilla.
                GameMode mode = player.getGameMode();
                if (mode == GameMode.CREATIVE || mode == GameMode.SPECTATOR) {
                    continue;
                }
                if (house.gameRules().enabled(GameRule.LOSE_HUNGER) && player.getFood() > 0) {
                    player.setFood(player.getFood() - 1);
                }
                float max = (float) player.getAttributeValue(Attribute.MAX_HEALTH);
                if (house.gameRules().enabled(GameRule.LOSE_HEALTH)) {
                    float next = player.getHealth() - HEALTH_DRAIN;
                    if (next <= 0f) {
                        player.kill();
                    } else {
                        player.setHealth(next);
                    }
                } else if (player.getHealth() < max && player.getFood() > 0) {
                    // Heal-back keeps the three rules consistent; an empty bar (LOSE_HUNGER) stops
                    // regen.
                    player.setHealth(Math.min(max, player.getHealth() + HEALTH_REGEN));
                }
            }
        }).repeat(Duration.ofSeconds(DRAIN_SECONDS)).schedule();
    }

    // The DamageTypes constants are package-private, so compare by registry name.
    private static boolean isFallDamage(EntityDamageEvent event) {
        String type = event.getDamage().getType().name();
        return type.equals("minecraft:fall") || type.equals("fall");
    }

    /**
     * Used when the owner/guest relationship changes without an instance entry (VisitorTest). No-op
     * outside a house.
     */
    public static void reapply(Player player) {
        if (player == null) {
            return;
        }
        HouseManager mgr = SandboxServices.houses();
        House house = mgr == null ? null : mgr.byInstance(player.getInstance());
        if (house == null) {
            return;
        }
        applyToPlayer(player, house);
        applyWorld(house);
    }

    public static void applyToOnline(House house) {
        applyWorld(house);
        for (Player player : house.instance().getPlayers()) {
            applyToPlayer(player, house);
        }
    }

    private static void applyToPlayer(Player player, House house) {
        // The default gamemode is for guests: anyone who may build here keeps their arrival mode. A
        // visitor-preview player resolves as a guest through Access.
        if (!Access.can(player, Capability.BUILD)) {
            player.setGameMode(house.gameRules().defaultGamemode());
        }
        // Health and food are per player but drains are per house, so top up whatever this house does
        // not drain on arrival. A draining house is left alone, so stepping out and in is no heal.
        if (!house.gameRules().enabled(GameRule.LOSE_HEALTH)) {
            player.setHealth((float) player.getAttributeValue(Attribute.MAX_HEALTH));
        }
        if (!house.gameRules().enabled(GameRule.LOSE_HUNGER)) {
            player.setFood(MAX_FOOD);
        }
        // Never strip flight a creative/spectator player has by virtue of their mode.
        boolean fly = Access.can(player, Capability.FLIGHT) || flightByGamemode(player.getGameMode());
        player.setAllowFlying(fly);
        if (!fly) {
            player.setFlying(false);
        }
    }

    /** The LOCK_TIME and BLOCK_UPDATES freezes. */
    public static void applyWorld(House house) {
        var clock = house.instance().defaultClock();
        if (house.gameRules().enabled(GameRule.LOCK_TIME)) {
            clock.time(6000); // noon
            clock.pause();
            house.instance().setWeather(Weather.CLEAR);
        } else {
            clock.resume();
        }
        // Mirror BLOCK_UPDATES onto the instance so block writes and the fluid-freeze tick read it
        // without a house lookup.
        if (house.instance() instanceof BoundedInstanceContainer bic) {
            bic.setBlockUpdatesEnabled(house.gameRules().enabled(GameRule.BLOCK_UPDATES));
        }
    }

    private static boolean flightByGamemode(GameMode mode) {
        return mode == GameMode.CREATIVE || mode == GameMode.SPECTATOR;
    }
}
