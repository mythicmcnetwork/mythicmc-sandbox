package com.mythicmc.sandboxmc.recipe;

import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.plot.PlotContext;
import com.mythicmc.sandboxmc.plot.Plots;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.ItemEntity;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.instance.InstanceTickEvent;
import net.minestom.server.event.instance.RemoveEntityFromInstanceEvent;
import net.minestom.server.event.inventory.InventoryButtonClickEvent;
import net.minestom.server.event.inventory.InventoryClickEvent;
import net.minestom.server.event.inventory.InventoryCloseEvent;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.event.player.PlayerBlockInteractEvent;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.event.player.PlayerPacketEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.inventory.AbstractInventory;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.inventory.PlayerInventory;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.network.packet.client.play.ClientCloseWindowPacket;
import net.minestom.server.network.packet.client.play.ClientPlaceRecipePacket;
import net.minestom.server.network.packet.server.play.PlaceGhostRecipePacket;
import net.minestom.server.network.packet.server.play.WindowPropertyPacket;
import net.minestom.server.sound.SoundEvent;
import net.minestom.server.utils.inventory.PlayerInventoryUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Crafting table, the inventory 2x2 grid, the recipe book, stonecutter and smithing table, plus the slot rules of
 * every furnace window. Ported from Arcade {@code RoundRecipes}; furnace cooking is {@link Furnaces}. Station
 * inputs return to the inventory on close, as in vanilla.
 */
public final class Workstations {
    private static final Logger LOGGER = LoggerFactory.getLogger(Workstations.class);
    private static final int[] CRAFT_INPUTS = {PlayerInventoryUtils.CRAFT_SLOT_1, PlayerInventoryUtils.CRAFT_SLOT_2,
            PlayerInventoryUtils.CRAFT_SLOT_3, PlayerInventoryUtils.CRAFT_SLOT_4};
    private static final Map<UUID, Session> PERSONAL = new ConcurrentHashMap<>();
    private static final Map<UUID, Session> OPENED = new ConcurrentHashMap<>();
    private static HouseManager houses;
    private static VanillaRecipes recipes;

    static final class Session {
        final AbstractInventory inventory;
        final String type;
        final int[] inputs;
        final int output, width;
        final Instance instance;
        final BlockVec position;
        List<ItemStack> last = List.of();
        VanillaRecipes.Match match;
        VanillaRecipes.Definition selected;
        Session(AbstractInventory inventory, String type, int[] inputs, int output, int width, Instance instance, BlockVec position) {
            this.inventory = inventory; this.type = type; this.inputs = inputs; this.output = output; this.width = width;
            this.instance = instance; this.position = position;
        }
        List<ItemStack> grid() { return Arrays.stream(inputs).mapToObj(inventory::getItemStack).toList(); }
        boolean furnace() { return Furnaces.isFurnace(type); }
    }

    private Workstations() {}

    /** The three block stations: recipe type, block, window, title key, input slots, output slot, grid width, take sound. */
    private enum Station {
        CRAFTING("crafting", "crafting_table", InventoryType.CRAFTING, "crafting", new int[]{1, 2, 3, 4, 5, 6, 7, 8, 9}, 0, 3, null),
        STONECUTTING("stonecutting", "stonecutter", InventoryType.STONE_CUTTER, "stonecutter", new int[]{0}, 1, 1, SoundEvent.UI_STONECUTTER_TAKE_RESULT),
        SMITHING("smithing", "smithing_table", InventoryType.SMITHING, "upgrade", new int[]{0, 1, 2}, 3, 1, SoundEvent.BLOCK_SMITHING_TABLE_USE);

        final String type, block, title;
        final InventoryType window;
        final int[] inputs;
        final int output, width;
        final SoundEvent sound;

        Station(String type, String block, InventoryType window, String title, int[] inputs, int output, int width, SoundEvent sound) {
            this.type = type; this.block = block; this.window = window; this.title = title;
            this.inputs = inputs; this.output = output; this.width = width; this.sound = sound;
        }

        static Station byBlock(String block) {
            for (Station station : values()) if (station.block.equals(block)) return station;
            return null;
        }

        static Station byType(String type) {
            for (Station station : values()) if (station.type.equals(type)) return station;
            throw new IllegalStateException("No workstation for recipe type " + type);
        }
    }

    /** Register before PlotBoundary: a disconnect must return a table's inputs before the inventory is banked. */
    public static void register(GlobalEventHandler events, HouseManager houseManager) {
        if (houses != null) return;
        houses = houseManager;
        recipes = VanillaRecipes.current();
        events.addListener(PlayerBlockInteractEvent.class, Workstations::interact);
        events.addListener(InventoryPreClickEvent.class, Workstations::click);
        events.addListener(InventoryClickEvent.class, e -> {
            var session = session(e.getPlayer(), Plots.window(e));
            if (session != null) refresh(session);
        });
        events.addListener(InventoryCloseEvent.class, e -> {
            var session = OPENED.get(e.getPlayer().getUuid());
            if (session != null && session.inventory == Plots.window(e)) release(e.getPlayer());
        });
        events.addListener(PlayerDisconnectEvent.class, e -> {
            release(e.getPlayer());
            PERSONAL.remove(e.getPlayer().getUuid());
        });
        // Fires before the next plot's inventory is swapped in, so inputs return to the plot they came from.
        events.addListener(RemoveEntityFromInstanceEvent.class, e -> {
            if (e.getEntity() instanceof Player player) release(player);
        });
        events.addListener(PlayerPacketEvent.class, e -> {
            if (e.isCancelled()) return;
            if (e.getPacket() instanceof ClientPlaceRecipePacket packet && playing(e.getPlayer())) {
                e.setCancelled(true);
                placeRecipe(e.getPlayer(), packet);
            } else if (e.getPacket() instanceof ClientCloseWindowPacket close && close.windowId() == 0
                    && e.getPlayer().getOpenInventory() == null && playing(e.getPlayer())) {
                closeGrid(e.getPlayer());
            }
        });
        events.addListener(InventoryButtonClickEvent.class, e -> {
            var session = OPENED.get(e.getPlayer().getUuid());
            if (session == null || !session.type.equals("stonecutting") || session.inventory != Plots.window(e)) return;
            var options = recipes.stonecutting(session.inventory.getItemStack(0));
            if (e.getButtonId() < 0 || e.getButtonId() >= options.size()) return;
            session.selected = options.get(e.getButtonId());
            session.last = List.of();
            refresh(session);
            property(session.inventory, 0, e.getButtonId());
        });
        events.addListener(InstanceTickEvent.class, e -> tick(e.getInstance()));
    }

    static boolean playing(Player player) {
        return player.getGameMode() != GameMode.SPECTATOR && houses.byInstance(player.getInstance()) != null;
    }

    private static PlayerInventory inventory(Player player) {
        PlotContext context = Plots.context(player);
        if (context == null) throw new IllegalStateException("Workstation used by " + player.getUsername() + " outside any instance");
        return context.inventory();
    }

    private static Session personal(Player player) {
        return PERSONAL.computeIfAbsent(player.getUuid(), _ -> new Session(inventory(player), "crafting", CRAFT_INPUTS,
                PlayerInventoryUtils.CRAFT_RESULT, 2, null, null));
    }

    /** The open station, else the furnace window being clicked, else the 2x2 grid when no window is open. */
    private static Session session(Player player, AbstractInventory clicked) {
        var opened = OPENED.get(player.getUuid());
        if (opened != null) return opened;
        if (clicked instanceof Inventory window && window == player.getOpenInventory()) {
            String type = Furnaces.recipeType(window.getInventoryType());
            return type == null ? null : new Session(window, type, new int[]{0}, 2, 1, null, null);
        }
        return player.getOpenInventory() == null && playing(player) ? personal(player) : null;
    }

    private static void interact(PlayerBlockInteractEvent event) {
        Player player = event.getPlayer();
        if (event.getHand() != PlayerHand.MAIN || event.isCancelled() || !playing(player)) return;
        // Registered before RegionEnforcement, so the region's Interact property is checked here.
        if (com.mythicmc.sandboxmc.region.RegionEnforcement.interactOff(player, event.getInstance(), event.getBlockPosition())) return;
        if (player.isSneaking() && (!player.getItemInMainHand().isAir() || !player.getItemInOffHand().isAir())) return;
        Station station = Station.byBlock(event.getBlock().key().value());
        if (station == null) return;
        event.setCancelled(true);
        event.setBlockingItemUse(true);
        player.closeInventory();
        var inventory = new Inventory(station.window, Component.translatable("container." + station.title));
        var session = new Session(inventory, station.type, station.inputs, station.output, station.width,
                event.getInstance(), event.getBlockPosition());
        if (player.openInventory((Inventory) session.inventory)) {
            OPENED.put(player.getUuid(), session);
            refresh(session);
        }
    }

    private static void refresh(Session session) {
        if (session.furnace()) return;
        var grid = session.grid();
        if (grid.equals(session.last)) return;
        session.last = grid;
        session.match = switch (session.type) {
            case "crafting" -> recipes.craft(grid, session.width);
            case "smithing" -> recipes.smithing(grid);
            case "stonecutting" -> session.selected != null && session.selected.inputs.getFirst().contains(grid.getFirst().material())
                    ? session.selected.consume(grid, session.selected.result) : null;
            default -> null;
        };
        session.inventory.setItemStack(session.output, session.match == null ? ItemStack.AIR : session.match.result());
    }

    private static void tick(Instance instance) {
        if (houses.byInstance(instance) == null) return;
        for (var player : instance.getPlayers()) {
            var session = PERSONAL.get(player.getUuid());
            if (session == null || !playing(player)) continue;
            if (player.getOpenInventory() == null) refresh(session);
            else { session.inventory.setItemStack(session.output, ItemStack.AIR); session.last = List.of(); }
        }
        for (var player : instance.getPlayers()) {
            var session = OPENED.get(player.getUuid());
            if (session == null) continue;
            boolean stationGone = !session.instance.getBlock(session.position).key().value()
                    .equals(Station.byType(session.type).block);
            if (!playing(player) || session.instance != instance || player.getOpenInventory() != session.inventory || stationGone
                    || player.getPosition().distanceSquared(session.position.add(.5, .5, .5)) > 64) {
                player.closeInventory();
                release(player);
            } else refresh(session);
        }
    }

    private static void release(Player player) {
        var session = OPENED.remove(player.getUuid());
        if (session == null) return;
        for (int slot : session.inputs) {
            var item = session.inventory.getItemStack(slot);
            session.inventory.setItemStack(slot, ItemStack.AIR);
            returnItem(player, item);
        }
        session.inventory.setItemStack(session.output, ItemStack.AIR);
    }

    /** Vanilla empties the 2x2 grid back into the inventory when the inventory screen closes. */
    private static void closeGrid(Player player) {
        var inventory = inventory(player);
        for (int slot : CRAFT_INPUTS) {
            var item = inventory.getItemStack(slot);
            inventory.setItemStack(slot, ItemStack.AIR);
            returnItem(player, item);
        }
        inventory.setItemStack(PlayerInventoryUtils.CRAFT_RESULT, ItemStack.AIR);
        var personal = PERSONAL.get(player.getUuid());
        if (personal != null) personal.last = List.of();
    }

    private static boolean valid(Session session, int slot, ItemStack incoming) {
        if (incoming.isAir()) return true;
        if (slot == session.output) return false;
        if (session.furnace()) return slot == 1 ? FurnaceFuels.ticks(recipes, incoming.material()) > 0 || incoming.material() == Material.BUCKET : slot == 0;
        if (session.type.equals("smithing")) return recipes.type("smithing_transform").stream().anyMatch(r -> r.inputs.get(slot).contains(incoming.material()))
                || recipes.type("smithing_trim").stream().anyMatch(r -> r.inputs.get(slot).contains(incoming.material()));
        return true;
    }

    private static void click(InventoryPreClickEvent event) {
        if (event.isCancelled()) return;
        var player = event.getPlayer();
        var session = session(player, Plots.window(event));
        if (session == null) return;
        var inventory = inventory(player);
        boolean inside = Plots.window(event) == session.inventory;
        var click = event.getClick();
        int slot = click.slot();
        if (click instanceof Click.Double) { event.setCancelled(true); collect(inventory, session); return; }
        if (click instanceof Click.Drag drag && inside) {
            var cursor = inventory.getCursorItem();
            var slots = drag.slots().stream().filter(s -> s >= session.inventory.getSize() || valid(session, s, cursor)).toList();
            event.setClick(switch (click) {
                case Click.LeftDrag _ -> new Click.LeftDrag(slots);
                case Click.RightDrag _ -> new Click.RightDrag(slots);
                default -> new Click.MiddleDrag(slots);
            });
            return;
        }
        if (inside && slot == session.output) { event.setCancelled(true); take(player, inventory, session, click); return; }
        if (click instanceof Click.LeftShift || click instanceof Click.RightShift) {
            if (session.inventory == inventory) return;
            event.setCancelled(true);
            shift(inventory, session, inside, slot);
            return;
        }
        if (inside && slot >= 0 && slot < session.inventory.getSize()) {
            ItemStack incoming = switch (click) {
                case Click.HotbarSwap swap -> inventory.getItemStack(swap.hotbarSlot());
                case Click.OffhandSwap _ -> inventory.getItemStack(PlayerInventoryUtils.OFFHAND_SLOT);
                default -> inventory.getCursorItem();
            };
            if (!valid(session, slot, incoming)) event.setCancelled(true);
        }
    }

    private static void take(Player player, PlayerInventory inventory, Session session, Click click) {
        boolean shift = click instanceof Click.LeftShift || click instanceof Click.RightShift;
        for (int iteration = 0; iteration < (shift ? 64 : 1); iteration++) {
            refresh(session);
            var output = session.inventory.getItemStack(session.output);
            if (output.isAir() || !session.furnace() && session.match == null) return;
            if (session.furnace()) {
                int count = click instanceof Click.Right ? (output.amount() + 1) / 2
                        : click instanceof Click.DropSlot drop && !drop.all() ? 1 : output.amount();
                if (!deliver(player, inventory, output.withAmount(count), click)) return;
                session.inventory.setItemStack(session.output, output.consume(count));
                return;
            }
            if (!deliver(player, inventory, output, click)) return;
            var match = session.match;
            for (int i = 0; i < session.inputs.length; i++) {
                int slot = session.inputs[i];
                var before = session.inventory.getItemStack(slot);
                if (before.isAir()) continue;
                var left = before.consume(1);
                var remainder = match.remaining().get(i);
                if (left.isAir()) left = remainder;
                else if (!remainder.isAir()) returnItem(player, remainder);
                session.inventory.setItemStack(slot, left);
            }
            SoundEvent sound = session.position == null ? null : Station.byType(session.type).sound;
            if (sound != null) session.instance.playSound(Sound.sound(sound, Sound.Source.BLOCK, 1, 1), session.position);
            session.last = List.of();
            refresh(session);
        }
    }

    private static boolean deliver(Player player, PlayerInventory inventory, ItemStack result, Click click) {
        if (click instanceof Click.LeftShift || click instanceof Click.RightShift) {
            var storage = Stacks.storage(inventory);
            if (!Stacks.insert(storage, result).isAir()) return false;
            Stacks.apply(inventory, storage);
            return true;
        }
        if (click instanceof Click.DropSlot) { drop(player, result); return true; }
        if (click instanceof Click.HotbarSwap || click instanceof Click.OffhandSwap) {
            int slot = click instanceof Click.HotbarSwap swap ? swap.hotbarSlot() : PlayerInventoryUtils.OFFHAND_SLOT;
            var current = inventory.getItemStack(slot);
            if (!current.isAir() && (!current.isSimilar(result) || current.amount() + result.amount() > result.maxStackSize())) return false;
            inventory.setItemStack(slot, current.isAir() ? result : current.withAmount(current.amount() + result.amount()));
            return true;
        }
        if (!(click instanceof Click.Left || click instanceof Click.Right)) return false;
        var cursor = inventory.getCursorItem();
        if (!cursor.isAir() && (!cursor.isSimilar(result) || cursor.amount() + result.amount() > result.maxStackSize())) return false;
        inventory.setCursorItem(cursor.isAir() ? result : cursor.withAmount(cursor.amount() + result.amount()));
        return true;
    }

    private static void shift(PlayerInventory inventory, Session session, boolean inside, int slot) {
        if (slot < 0) return;
        if (inside) {
            var storage = Stacks.storage(inventory);
            var left = Stacks.insert(storage, session.inventory.getItemStack(slot));
            Stacks.apply(inventory, storage);
            session.inventory.setItemStack(slot, left);
        } else {
            var stack = inventory.getItemStack(slot);
            int[] destinations = session.furnace() ? new int[]{recipes.cooking(session.type, stack) != null ? 0 : 1} : session.inputs;
            for (int target : destinations) {
                if (!valid(session, target, stack)) continue;
                var present = session.inventory.getItemStack(target);
                int room = present.isAir() ? stack.maxStackSize() : present.isSimilar(stack) ? present.maxStackSize() - present.amount() : 0;
                int moved = Math.min(room, stack.amount());
                if (moved > 0) {
                    session.inventory.setItemStack(target, stack.withAmount((present.isAir() ? 0 : present.amount()) + moved));
                    stack = stack.consume(moved);
                }
                if (stack.isAir()) break;
            }
            inventory.setItemStack(slot, stack);
        }
        refresh(session);
    }

    private static void collect(PlayerInventory inventory, Session session) {
        var cursor = inventory.getCursorItem();
        if (cursor.isAir()) return;
        var sources = session.inventory == inventory ? List.<AbstractInventory>of(inventory) : List.of(session.inventory, inventory);
        for (var source : sources) for (int i = 0; i < (source == inventory ? 36 : source.getSize()); i++) {
            if (source == session.inventory && i == session.output) continue;
            var item = source.getItemStack(i);
            if (!item.isSimilar(cursor)) continue;
            int amount = Math.min(item.amount(), cursor.maxStackSize() - cursor.amount());
            if (amount > 0) { source.setItemStack(i, item.consume(amount)); cursor = cursor.withAmount(cursor.amount() + amount); }
        }
        inventory.setCursorItem(cursor);
        refresh(session);
    }

    private static void returnItem(Player player, ItemStack item) {
        var inventory = inventory(player);
        var storage = Stacks.storage(inventory);
        var rest = Stacks.insert(storage, item);
        Stacks.apply(inventory, storage);
        if (!rest.isAir()) drop(player, rest);
    }

    private static void drop(Player player, ItemStack stack) {
        if (stack.isAir()) return;
        var item = new ItemEntity(stack);
        item.setPickupDelay(Duration.ofMillis(500));
        item.scheduleRemove(Duration.ofMinutes(5));
        Pos at = player.getPosition().add(0, 1, 0);
        PlotContext context = Plots.context(player);
        if (context == null) {
            LOGGER.warn("Lost {} from {}'s crafting grid: they left every instance first", stack, player.getUsername());
            return;
        }
        context.spawn(item, at);
    }

    static void property(AbstractInventory inventory, int property, int value) {
        if (inventory instanceof Inventory window)
            window.sendPacketToViewers(new WindowPropertyPacket(window.getWindowId(), (short) property, (short) value));
    }

    private static void placeRecipe(Player player, ClientPlaceRecipePacket packet) {
        var session = session(player, player.getOpenInventory());
        if (session == null || session.inventory.getWindowId() != packet.windowId()) return;
        var display = MinecraftServer.getRecipeManager().getRecipeDisplay(packet.recipeDisplayId(), player);
        var definition = recipes.displayed(display);
        if (definition == null) return;
        if (!RecipePlacement.fill(inventory(player), session.inventory, session.inputs, session.type, session.width, definition, packet.makeAll()))
            player.sendPacket(new PlaceGhostRecipePacket(packet.windowId(), display));
        refresh(session);
    }
}
