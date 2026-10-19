package com.mythicmc.sandboxmc.container;

import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.text.Text;
import net.kyori.adventure.sound.Sound;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.event.inventory.InventoryCloseEvent;
import net.minestom.server.event.player.PlayerBlockBreakEvent;
import net.minestom.server.event.player.PlayerBlockInteractEvent;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.inventory.AbstractInventory;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.network.packet.server.play.BlockActionPacket;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Makes container blocks work (Minestom opens nothing on a chest click) with Hypixel-style chest modes. Owners who {@code canManage} the house get the {@link ChestModeMenu}; guests get the behaviour of the container's {@link ChestMode}.
 * Open/close animates the lid and plays the vanilla sound, counted per block so a shared chest stays open while any viewer remains.
 */
public final class Containers {

    private static final Map<UUID, View> VIEWING = new ConcurrentHashMap<>();
    // blockKey (instance uuid + position) to open-viewer count, so the lid closes only when the last viewer leaves.
    private static final Map<String, Integer> OPEN_COUNT = new ConcurrentHashMap<>();
    private static boolean registered = false;

    // posKey is the store key: "x,y,z", or "right+left" for a double chest.
    private record View(Inventory inventory, House house, String posKey, Instance instance,
                        Block block, ChestMode mode) {
        String blockKey() {
            return instance.getUuid() + "|" + posKey;
        }

        boolean covers(Instance at, String half) {
            return instance == at && List.of(posKey.split("\\+")).contains(half);
        }

        boolean writesBack() {
            return mode != ChestMode.REPLICATE;
        }
    }

    private Containers() {
    }

    public static void register(HouseManager houses) {
        if (registered) {
            return;
        }
        registered = true;
        var events = MinecraftServer.getGlobalEventHandler();

        events.addListener(PlayerBlockInteractEvent.class, event -> {
            if (event.getHand() != PlayerHand.MAIN || event.isCancelled()) {
                return; // the event fires once per hand; only act on the main hand
            }
            Block block = event.getBlock();
            if (ContainerKind.typeOf(block) == null) {
                return;
            }
            Player player = event.getPlayer();
            // Registered before RegionEnforcement, so the region's Interact property is checked here.
            if (com.mythicmc.sandboxmc.region.RegionEnforcement.interactOff(player, event.getInstance(), event.getBlockPosition())) {
                return;
            }
            House house = houses.byInstance(event.getInstance());
            if (house == null) {
                return;
            }
            boolean owner = Access.can(player, Capability.CONTAINERS);
            boolean sneaking = player.isSneaking();
            boolean emptyHand = player.getItemInMainHand().isAir();
            String posKey = storeKey(event.getInstance(), event.getBlockPosition(), block);

            if (owner && sneaking && emptyHand) {
                event.setBlockingItemUse(true);
                new ChestModeMenu(house, posKey, block).open(player);
                return;
            }
            // Sneaking with an item held is vanilla's place-against-container; leave it to the place path (VisitGuard cancels a guest's place).
            if (sneaking && !emptyHand) {
                return;
            }
            event.setBlockingItemUse(true);
            switch (house.containers().mode(posKey)) {
                case CLOSED -> {
                    player.sendActionBar(owner
                            ? Text.color(Style.LORE + Strings.text("container.containers.closed-owner"))
                            : Text.color(Style.DESTRUCTIVE + Strings.text("container.containers.closed-guest")));
                    Sounds.fail(player);
                }
                case OPEN -> openStorage(player, house, posKey, block);
                case REPLICATE -> openReplica(player, house, posKey, block);
            }
        });

        events.addListener(InventoryCloseEvent.class,
                event -> handleClose(event.getPlayer(), event.getInventory()));

        // Safety net: a disconnect may not fire an inventory close, so release the block here too.
        events.addListener(PlayerDisconnectEvent.class, event -> handleDisconnect(event.getPlayer().getUuid()));

        events.addListener(PlayerBlockBreakEvent.class, event -> {
            if (ContainerKind.typeOf(event.getBlock()) == null) {
                return;
            }
            House house = houses.byInstance(event.getInstance());
            if (house == null) {
                return;
            }
            // VisitGuard cancels a guest's break but this listener runs regardless, so without this guard a visitor left-clicking a chest would wipe its stored items.
            // A Visitor Mining break is a real break too, or its stored items would reappear in the next chest placed there.
            if (event.isCancelled() || !(Access.can(event.getPlayer(), Capability.BUILD)
                    || com.mythicmc.sandboxmc.region.RegionEnforcement.visitorMayBreak(event.getPlayer(), event.getBlockPosition()))) {
                return;
            }
            String posKey = key(event.getBlockPosition());
            // Write a double chest back first, so the surviving half keeps its items.
            evict(event.getInstance(), List.of(posKey), null);
            house.containers().remove(posKey);
        });
    }

    public static void openStorage(Player player, House house, String posKey, Block block) {
        Instance instance = player.getInstance();
        InventoryType type = type(posKey, block);
        if (instance == null || type == null) {
            return;
        }
        evict(instance, List.of(posKey.split("\\+")), posKey);
        Inventory inventory = house.containers().open(posKey, type, title(posKey, block));
        beginView(player, new View(inventory, house, posKey, instance, block, ChestMode.OPEN));
    }

    private static void openReplica(Player player, House house, String posKey, Block block) {
        Instance instance = player.getInstance();
        InventoryType type = type(posKey, block);
        if (instance == null || type == null) {
            return;
        }
        evict(instance, List.of(posKey.split("\\+")), posKey);
        Inventory inventory = house.containers().snapshot(posKey, type, title(posKey, block));
        beginView(player, new View(inventory, house, posKey, instance, block, ChestMode.REPLICATE));
    }

    private static boolean paired(String posKey) {
        return posKey.indexOf('+') >= 0;
    }

    private static InventoryType type(String posKey, Block block) {
        return paired(posKey) ? InventoryType.CHEST_6_ROW : ContainerKind.typeOf(block);
    }

    private static net.kyori.adventure.text.Component title(String posKey, Block block) {
        return paired(posKey) ? net.kyori.adventure.text.Component.translatable("container.chestDouble")
                : ContainerKind.vanillaTitle(block);
    }

    /** "x,y,z", or "right+left" when the block is half of a matching double chest (vanilla puts the right half first). */
    static String storeKey(Instance instance, BlockVec at, Block block) {
        String type = block.getProperty("type");
        String facing = block.getProperty("facing");
        if (!ContainerKind.hasLid(block) || facing == null || (!"left".equals(type) && !"right".equals(type))) {
            return key(at);
        }
        int[] clockwise = switch (facing) {
            case "north" -> new int[]{1, 0};
            case "east" -> new int[]{0, 1};
            case "south" -> new int[]{-1, 0};
            default -> new int[]{0, -1};
        };
        int sign = type.equals("left") ? 1 : -1;
        BlockVec other = at.add(clockwise[0] * sign, 0, clockwise[1] * sign);
        Block neighbor = instance.getBlock(other);
        if (!neighbor.compare(block) || !Objects.equals(neighbor.getProperty("facing"), facing)
                || !Objects.equals(neighbor.getProperty("type"), type.equals("left") ? "right" : "left")) {
            return key(at);
        }
        return type.equals("right") ? ContainerStore.pairKey(key(at), key(other)) : ContainerStore.pairKey(key(other), key(at));
    }

    /**
     * Close every view sharing a half with {@code halves} except {@code keep}, writing each back first. Runs before a
     * chest that just paired or split is filled, so one shape's view never overwrites the other's.
     */
    private static void evict(Instance instance, List<String> halves, String keep) {
        List<UUID> evicted = new ArrayList<>();
        VIEWING.forEach((id, view) -> {
            if (view.posKey().equals(keep)) return;
            for (String half : halves) {
                if (view.covers(instance, half)) {
                    evicted.add(id);
                    return;
                }
            }
        });
        for (UUID id : evicted) {
            View view = VIEWING.remove(id);
            if (view == null) continue;
            release(view);
            Player viewer = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(id);
            if (viewer != null) viewer.closeInventory();
        }
    }

    private static void beginView(Player player, View view) {
        VIEWING.put(player.getUuid(), view);
        int count = OPEN_COUNT.merge(view.blockKey(), 1, Integer::sum);
        if (count == 1) {
            animate(view, true);
        }
        player.openInventory(view.inventory());
    }

    private static void handleClose(Player player, AbstractInventory closed) {
        View view = VIEWING.get(player.getUuid());
        // Ignore the close of a chest-mode menu as its Edit Contents inventory opens over it.
        if (view == null || closed != view.inventory()) {
            return;
        }
        VIEWING.remove(player.getUuid());
        release(view);
    }

    private static void handleDisconnect(UUID player) {
        View view = VIEWING.remove(player);
        if (view != null) {
            release(view);
        }
    }

    private static void release(View view) {
        if (view.writesBack()) {
            view.house().containers().writeBack(view.posKey());
        }
        int count = OPEN_COUNT.merge(view.blockKey(), -1, Integer::sum);
        if (count <= 0) {
            OPEN_COUNT.remove(view.blockKey());
            animate(view, false);
            if (view.writesBack()) {
                view.house().containers().dropOpen(view.posKey());
            }
        }
    }

    private static void animate(View view, boolean opening) {
        String[] halves = view.posKey().split("\\+");
        if (ContainerKind.hasLid(view.block())) {
            for (String half : halves) {
                view.instance().sendGroupedPacket(
                        new BlockActionPacket(point(half), (byte) 1, (byte) (opening ? 1 : 0), view.block()));
            }
        }
        Sound sound = opening ? ContainerKind.openSound(view.block()) : ContainerKind.closeSound(view.block());
        if (sound != null) {
            Point first = point(halves[0]);
            Point center = halves.length == 1 ? first : first.add(point(halves[1])).mul(0.5);
            view.instance().playSound(sound, center.add(0.5, 0.5, 0.5));
        }
    }

    private static String key(BlockVec pos) {
        return pos.blockX() + "," + pos.blockY() + "," + pos.blockZ();
    }

    private static Point point(String posKey) {
        String[] parts = posKey.split(",");
        return new Vec(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
    }
}
