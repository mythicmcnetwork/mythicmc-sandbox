package com.mythicmc.sandboxmc.recipe;

import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.plot.Plots;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.nbt.BinaryTag;
import net.kyori.adventure.nbt.CompoundBinaryTag;
import net.kyori.adventure.nbt.ListBinaryTag;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.ItemEntity;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.player.PlayerBlockInteractEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockHandler;
import net.minestom.server.item.ItemStack;
import net.minestom.server.tag.Tag;

import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Campfire cooking: up to four items sit on a lit campfire and pop off cooked. The items are the block's own
 * {@code Items} tag, so they render and survive a restart; cooking times live on the instance and restart with
 * it. Placing food needs BUILD, like any edit. Ported from Arcade {@code RoundRecipes}.
 */
public final class Campfires {
    static final Tag<BinaryTag> ITEMS = Tag.NBT("Items");
    private static final Tag<Map<Long, int[]>> TIMES = Tag.<Map<Long, int[]>>Transient("sandbox:campfire_times");
    private static final BlockHandler HANDLER = new BlockHandler() {
        @Override public Key getKey() { return Key.key("minecraft:campfire"); }
        @Override public Collection<Tag<?>> getBlockEntityTags() { return List.of(ITEMS); }
        @Override public boolean isTickable() { return true; }
        @Override public void tick(Tick tick) { cook(tick.getInstance(), tick.getBlockPosition(), tick.getBlock()); }
    };
    private static VanillaRecipes recipes;

    private Campfires() {}

    /** Before BlockEntityVisibility, which would otherwise give campfires an inert handler. */
    public static void register(GlobalEventHandler events) {
        recipes = VanillaRecipes.current();
        var blocks = MinecraftServer.getBlockManager();
        blocks.registerHandler(Key.key("minecraft:campfire"), () -> HANDLER);
        blocks.registerHandler(Block.SOUL_CAMPFIRE.key(), () -> HANDLER);
        events.addListener(PlayerBlockInteractEvent.class, Campfires::place);
    }

    private static void place(PlayerBlockInteractEvent event) {
        Block block = event.getBlock();
        if (event.isCancelled() || !block.compare(Block.CAMPFIRE) && !block.compare(Block.SOUL_CAMPFIRE)) return;
        var player = event.getPlayer();
        var item = player.getItemInHand(event.getHand());
        if (!"true".equals(block.getProperty("lit")) || recipes.cooking("campfire_cooking", item) == null
                || !Access.can(player, Capability.BUILD)) return;
        // Registered before RegionEnforcement, so the region's Interact property is checked here.
        if (com.mythicmc.sandboxmc.region.RegionEnforcement.interactOff(player, event.getInstance(), event.getBlockPosition())) return;
        var instance = event.getInstance();
        var at = event.getBlockPosition();
        ItemStack[] items = items(instance.getBlock(at));
        for (int i = 0; i < items.length; i++) {
            if (!items[i].isAir()) continue;
            items[i] = item.withAmount(1);
            times(instance).computeIfAbsent(index(at), _ -> new int[4])[i] = 0;
            instance.setBlock(at, withItems(instance.getBlock(at), items));
            if (player.getGameMode() != GameMode.CREATIVE) player.setItemInHand(event.getHand(), item.consume(1));
            event.setCancelled(true);
            event.setBlockingItemUse(true);
            return;
        }
    }

    static void cook(Instance instance, Point at, Block block) {
        if (!(block.getTag(ITEMS) instanceof ListBinaryTag list) || list.size() == 0) {
            if (instance.hasTag(TIMES)) times(instance).remove(index(at));
            return;
        }
        ItemStack[] items = items(block);
        int[] ticks = times(instance).computeIfAbsent(index(at), _ -> new int[4]);
        boolean lit = "true".equals(block.getProperty("lit"));
        boolean[] cookedSlots = new boolean[items.length];
        boolean changed = false;
        for (int i = 0; i < items.length; i++) {
            if (items[i].isAir()) continue;
            if (!lit) { ticks[i] = Math.max(0, ticks[i] - 2); continue; }
            var recipe = recipes.cooking("campfire_cooking", items[i]);
            if (recipe == null || ++ticks[i] < recipe.cookingTicks) continue;
            var cooked = new ItemEntity(recipe.result);
            cooked.setPickupDelay(Duration.ofMillis(500));
            cooked.scheduleRemove(Duration.ofMinutes(5));
            Plots.spawnFrom(instance, cooked, new Pos(at.blockX() + .5, at.blockY() + 1, at.blockZ() + .5));
            ticks[i] = 0;
            cookedSlots[i] = true;
            changed = true;
        }
        if (!changed) return;
        // Next tick: replacing a block from inside its own chunk tick would edit the map being walked. Re-read the
        // items then, so food placed in the meantime survives; only the cooked slots are cleared.
        instance.scheduleNextTick(i -> {
            Block now = i.getBlock(at);
            if (!now.compare(block)) return;
            ItemStack[] current = items(now);
            for (int slot = 0; slot < current.length; slot++) {
                if (cookedSlots[slot]) current[slot] = ItemStack.AIR;
            }
            i.setBlock(at, withItems(now, current));
        });
    }

    static ItemStack[] items(Block block) {
        ItemStack[] items = {ItemStack.AIR, ItemStack.AIR, ItemStack.AIR, ItemStack.AIR};
        if (block.getTag(ITEMS) instanceof ListBinaryTag list) {
            for (BinaryTag entry : list) {
                if (!(entry instanceof CompoundBinaryTag compound)) continue;
                int slot = compound.getByte("Slot");
                if (slot >= 0 && slot < items.length) items[slot] = ItemStack.fromItemNBT(compound);
            }
        }
        return items;
    }

    private static Block withItems(Block block, ItemStack[] items) {
        var list = ListBinaryTag.builder();
        for (int i = 0; i < items.length; i++) if (!items[i].isAir())
            list.add(items[i].toItemNBT(MinecraftServer.process()).putByte("Slot", (byte) i));
        return block.withHandler(HANDLER).withTag(ITEMS, list.build());
    }

    private static Map<Long, int[]> times(Instance instance) {
        Map<Long, int[]> times = instance.getTag(TIMES);
        if (times == null) {
            times = new ConcurrentHashMap<>();
            instance.setTag(TIMES, times);
        }
        return times;
    }

    private static long index(Point at) {
        return ((long) at.blockX() & 0x3FFFFFF) << 38 | ((long) at.blockZ() & 0x3FFFFFF) << 12 | (at.blockY() & 0xFFF);
    }
}
