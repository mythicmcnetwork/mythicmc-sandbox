package com.mythicmc.sandboxmc.blocktrigger;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.build.mode.BuildMode;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.Behaviour;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.engine.trigger.OnBlockBreakTrigger;
import com.mythicmc.sandboxmc.engine.trigger.OnBlockPlaceTrigger;
import com.mythicmc.sandboxmc.engine.trigger.OnBlockPoweredTrigger;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.entity.Player;
import net.minestom.server.event.player.PlayerBlockBreakEvent;
import net.minestom.server.event.player.PlayerBlockPlaceEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.timer.TaskSchedule;

import java.util.ArrayList;
import java.util.List;

/**
 * Register after VisitGuard: this has the final say on the break's cancel state. Build Mode players are
 * ignored.
 */
public final class BlockTriggerRuntime {

    private BlockTriggerRuntime() {
    }

    public static void register() {
        var events = MinecraftServer.getGlobalEventHandler();

        events.addListener(PlayerBlockBreakEvent.class, event -> {
            Player player = event.getPlayer();
            if (BuildMode.isEditing(player)) {
                return; // editing, not playing
            }
            House house = houseOf(player);
            if (house == null) {
                return;
            }
            BlockVec pos = event.getBlockPosition();
            BlockTrigger trigger = store().get(house, pos);
            if (trigger == null) {
                return; // an ordinary block: leave the break (and the guest guard's verdict) untouched
            }

            fire(player, house, event.getInstance(), event.getBlock(), pos, OnBlockBreakTrigger.ID,
                    trigger.behaviours);

            if (trigger.unbreakable) {
                event.setCancelled(true); // overrides everything, including an owner's own break
                return;
            }
            // VisitGuard defers to wiredBreakable(), so there is nothing to un-cancel here.
            if (trigger.regenSeconds > 0) {
                scheduleRegen(event.getInstance(), pos, event.getBlock(), trigger.regenSeconds);
            }
        });

        events.addListener(PlayerBlockPlaceEvent.class, event -> {
            Player player = event.getPlayer();
            if (BuildMode.isEditing(player)) {
                return;
            }
            House house = houseOf(player);
            if (house == null) {
                return;
            }
            BlockVec pos = event.getBlockPosition();
            BlockTrigger trigger = store().get(house, pos);
            if (trigger == null) {
                return;
            }
            fire(player, house, event.getInstance(), event.getBlock(), pos, OnBlockPlaceTrigger.ID,
                    trigger.behaviours);
        });
    }

    /** Wired positions the redstone tick watches for {@link OnBlockPoweredTrigger}. */
    public static List<BlockVec> poweredTriggers(House house) {
        BlockTriggerStore store = store();
        return store == null ? List.of() : store.positions(house, OnBlockPoweredTrigger.ID);
    }

    /** A wired block turned on. {@code player} is who pressed it, or null when a signal did. */
    public static void powered(Player player, House house, Instance instance, Block block, BlockVec pos) {
        BlockTriggerStore store = store();
        // Pressing a button is play even in creative, so an owner can test their wiring as they build.
        if (store == null) {
            return;
        }
        BlockTrigger trigger = store.get(house, pos);
        if (trigger != null) {
            fire(player, house, instance, block, pos, OnBlockPoweredTrigger.ID, trigger.behaviours);
        }
    }

    private static void fire(Player player, House house, Instance instance, Block block, BlockVec pos,
                             String triggerId, List<Behaviour> behaviours) {
        if (behaviours == null || behaviours.isEmpty()) {
            return;
        }
        Engine engine = SandboxServices.engine();
        if (engine == null) {
            return;
        }
        ActionContext ctx = engine.context(player, instance)
                .withData("block", block.key().value())
                .withData("block_pos", pos);
        // Snapshot so a concurrent editor edit can't trip iteration on the event thread.
        for (Behaviour behaviour : new ArrayList<>(behaviours)) {
            if (behaviour == null || behaviour.trigger == null || !triggerId.equals(behaviour.trigger.typeId)) {
                continue;
            }
            if (engine.testAll(behaviour.conditions, ctx, behaviour.match)) {
                engine.run(behaviour.onPass, ctx);
            } else {
                engine.run(behaviour.onFail, ctx);
            }
        }
    }

    private static void scheduleRegen(Instance instance, BlockVec pos, Block block, int seconds) {
        MinecraftServer.getSchedulerManager().buildTask(() -> {
            if (instance.isRegistered() && instance.getBlock(pos).isAir()) {
                instance.setBlock(pos, block);
            }
        }).delay(TaskSchedule.tick(seconds * 20)).schedule();
    }

    /**
     * Lets VisitGuard pass the break of a wired breakable block, so the two never fight over the cancel
     * state.
     */
    public static boolean wiredBreakable(Player player, net.minestom.server.coordinate.Point pos) {
        if (player == null || pos == null) {
            return false;
        }
        House house = houseOf(player);
        BlockTriggerStore store = store();
        if (house == null || store == null) {
            return false;
        }
        BlockTrigger trigger = store.get(house, pos);
        return trigger != null && !trigger.unbreakable;
    }

    private static House houseOf(Player player) {
        HouseManager houses = SandboxServices.houses();
        return houses == null ? null : houses.byInstance(player.getInstance());
    }

    private static BlockTriggerStore store() {
        return SandboxServices.blockTriggers();
    }
}
