package com.mythicmc.sandboxmc.region;

import module java.base;

import com.mythicmc.sandboxmc.core.gui.support.InputFmt;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.plot.PlotContext;
import com.mythicmc.sandboxmc.plot.Plots;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.MinecraftServer;
import net.minestom.server.color.Color;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.item.ItemDropEvent;
import net.minestom.server.event.player.PlayerBlockBreakEvent;
import net.minestom.server.event.player.PlayerBlockInteractEvent;
import net.minestom.server.event.player.PlayerBlockPlaceEvent;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.event.player.PlayerHandAnimationEvent;
import net.minestom.server.event.player.PlayerStartDiggingEvent;
import net.minestom.server.event.player.PlayerSwapItemEvent;
import net.minestom.server.event.player.PlayerUseItemEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.network.packet.server.play.ParticlePacket;
import net.minestom.server.particle.Particle;
import net.minestom.server.tag.Tag;
import net.minestom.server.timer.TaskSchedule;

/**
 * The Region Tool: its own two-corner selection, separate from the build wand, with a shape (box, sphere, cylinder)
 * and a live particle preview drawn only to the holder, plus a dim outline of the plot's existing regions. Right-click
 * in the air opens {@link RegionsMenu}, whose Create and Add Box read {@link #selection}. A selection belongs to the
 * instance it was made in and is ignored anywhere else.
 */
public final class RegionTool {

    private static final Tag<Boolean> TOOL = Tag.Boolean("sandbox_region_tool");
    private static final String K = "region.region-tool.";

    private static final int PREVIEW_TICKS = 4;
    private static final int ACTIONBAR_EVERY = 5;
    private static final int SELECTION_POINTS = 900;
    private static final int REGION_POINTS = 300;
    private static final int TOTAL_POINTS = 3500;
    private static final double REGION_RANGE = 96;
    private static final double REACH = 6;
    /** A right-click on a block is followed by a use-item packet for the same click; ignore that echo. */
    private static final long ECHO_NANOS = 150_000_000L;

    private static final Color CORNER = new Color(0xFFE056);
    private static final Color BOUNDS = new Color(0x6E7781);
    private static final Color OTHER = new Color(0x9AA0A6);

    record Pick(Instance instance, BlockVec first, BlockVec second, RegionShape shape) {
        RegionBox box() {
            return first == null || second == null ? null : RegionBox.of(first, second, shape);
        }
    }

    private static final Map<UUID, Pick> PICKS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_BLOCK_CLICK = new ConcurrentHashMap<>();
    private static HouseManager houses;
    private static long ticks;

    private RegionTool() {
    }

    public static ItemStack item() {
        Lore lore = new Lore();
        lore.add(Strings.text(K + "item.category"));
        lore.addEmpty();
        usage(lore, InputFmt.LEFT_CLICK_GREEN, "first");
        lore.addEmpty();
        usage(lore, InputFmt.RIGHT_CLICK_GREEN, "second");
        lore.addEmpty();
        usage(lore, "<green>" + InputFmt.KEYBOARD, "shape");
        lore.addEmpty();
        usage(lore, InputFmt.RIGHT_CLICK_GREEN, "make");
        lore.addEmpty();
        usage(lore, InputFmt.SNEAK_LCLICK_GREEN, "clear");
        return MenuStack.of(Material.AMETHYST_SHARD, MiniText.mm(Strings.text(K + "item.name")), lore)
                .withTag(TOOL, true);
    }

    /** The {@link RegionsMenu} tile handing out the tool. */
    public static ItemStack pickupTile() {
        Lore lore = new Lore();
        lore.add(Strings.text(K + "pickup.command"));
        lore.add(Strings.text(K + "item.category"));
        lore.addEmpty();
        usage(lore, InputFmt.LEFT_CLICK_GREEN, "first");
        lore.addEmpty();
        usage(lore, InputFmt.RIGHT_CLICK_GREEN, "second");
        lore.addEmpty();
        usage(lore, "<green>" + InputFmt.KEYBOARD, "shape");
        lore.addEmpty();
        lore.add(Strings.text(K + "pickup.click"));
        return MenuStack.of(Material.AMETHYST_SHARD, MiniText.mm(Strings.text(K + "item.name")), lore);
    }

    /** Puts the tool in the player's inventory for the plot they stand in, unless one is already there. */
    public static void give(Player player) {
        PlotContext plot = Plots.context(player);
        if (plot == null || editable(player) == null) {
            return;
        }
        for (ItemStack stack : plot.inventory().getItemStacks()) {
            if (isTool(stack)) {
                Sounds.fail(player);
                Msg.oops(player, Strings.text(K + "error.already-have"));
                return;
            }
        }
        if (!plot.give(item())) {
            Sounds.fail(player);
            Msg.oops(player, Strings.text(K + "error.inventory-full"));
            return;
        }
        Sounds.success(player);
        Msg.success(player, Strings.text(K + "given"));
    }

    private static void usage(Lore lore, String icon, String key) {
        lore.add(Strings.text(K + "item." + key + ".header", "icon", icon));
        lore.wrap(Strings.text(K + "item." + key + ".body"));
    }

    public static boolean isTool(ItemStack stack) {
        return stack != null && Boolean.TRUE.equals(stack.getTag(TOOL));
    }

    /** The finished selection {@code player} made in {@code instance}, or null when there is none there. */
    public static RegionBox selection(Player player, Instance instance) {
        Pick pick = PICKS.get(player.getUuid());
        return pick == null || pick.instance() != instance ? null : pick.box();
    }

    public static void clear(Player player) {
        PICKS.remove(player.getUuid());
    }

    public static void register(HouseManager houseManager) {
        houses = houseManager;
        GlobalEventHandler events = MinecraftServer.getGlobalEventHandler();

        events.addListener(PlayerBlockBreakEvent.class, event -> {
            if (holds(event.getPlayer())) {
                event.setCancelled(true);
                leftClickBlock(event.getPlayer(), event.getBlockPosition());
            }
        });
        events.addListener(PlayerStartDiggingEvent.class, event -> {
            if (holds(event.getPlayer())) {
                event.setCancelled(true);
                leftClickBlock(event.getPlayer(), event.getBlockPosition());
            }
        });
        events.addListener(PlayerHandAnimationEvent.class, event -> {
            Player player = event.getPlayer();
            if (event.getHand() == PlayerHand.MAIN && holds(player) && player.isSneaking() && targetBlock(player) == null) {
                clearSelection(player);
            }
        });
        events.addListener(PlayerBlockInteractEvent.class, event -> {
            if (event.getHand() != PlayerHand.MAIN || !holds(event.getPlayer())) {
                return;
            }
            event.setCancelled(true);
            event.setBlockingItemUse(true);
            LAST_BLOCK_CLICK.put(event.getPlayer().getUuid(), System.nanoTime());
            setCorner(event.getPlayer(), event.getBlockPosition(), false);
        });
        events.addListener(PlayerBlockPlaceEvent.class, event -> {
            if (holds(event.getPlayer())) {
                event.setCancelled(true);
            }
        });
        events.addListener(PlayerUseItemEvent.class, event -> {
            if (event.getHand() != PlayerHand.MAIN || !holds(event.getPlayer())) {
                return;
            }
            event.setCancelled(true);
            Long last = LAST_BLOCK_CLICK.get(event.getPlayer().getUuid());
            if (last != null && System.nanoTime() - last < ECHO_NANOS) {
                return;
            }
            openMenu(event.getPlayer());
        });
        events.addListener(PlayerSwapItemEvent.class, event -> {
            if (holds(event.getPlayer())) {
                event.setCancelled(true);
                cycleShape(event.getPlayer());
            }
        });
        events.addListener(ItemDropEvent.class, event -> {
            if (isTool(event.getItemStack())) {
                event.setCancelled(true);
            }
        });
        events.addListener(PlayerDisconnectEvent.class, event -> {
            PICKS.remove(event.getPlayer().getUuid());
            LAST_BLOCK_CLICK.remove(event.getPlayer().getUuid());
        });

        MinecraftServer.getSchedulerManager().buildTask(RegionTool::tick)
                .repeat(TaskSchedule.tick(PREVIEW_TICKS)).schedule();
    }

    private static boolean holds(Player player) {
        return isTool(player.getItemInMainHand());
    }

    /** The house the player may edit regions in, or null after telling them why not. */
    private static House editable(Player player) {
        House house = houses == null ? null : houses.byInstance(player.getInstance());
        if (house == null) {
            Sounds.fail(player);
            Msg.fail(player, Strings.text(K + "error.outside"));
            return null;
        }
        if (!Access.can(player, Capability.SCRIPTING)) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text(K + "error.no-permission"));
            return null;
        }
        return house;
    }

    private static Pick current(Player player) {
        Pick pick = PICKS.get(player.getUuid());
        if (pick == null || pick.instance() != player.getInstance()) {
            return new Pick(player.getInstance(), null, null, pick == null ? RegionShape.CUBOID : pick.shape());
        }
        return pick;
    }

    private static void leftClickBlock(Player player, BlockVec block) {
        if (player.isSneaking()) {
            clearSelection(player);
        } else {
            setCorner(player, block, true);
        }
    }

    private static void setCorner(Player player, BlockVec block, boolean first) {
        if (editable(player) == null) {
            return;
        }
        Pick pick = current(player);
        BlockVec at = new BlockVec(block.blockX(), block.blockY(), block.blockZ());
        if ((first ? at.equals(pick.first()) : at.equals(pick.second()))) {
            return;
        }
        Pick next = first ? new Pick(pick.instance(), at, pick.second(), pick.shape())
                : new Pick(pick.instance(), pick.first(), at, pick.shape());
        PICKS.put(player.getUuid(), next);
        Sounds.click(player);
        sendStatus(player, next);
    }

    private static void cycleShape(Player player) {
        if (editable(player) == null) {
            return;
        }
        Pick pick = current(player);
        Pick next = new Pick(pick.instance(), pick.first(), pick.second(), pick.shape().next());
        PICKS.put(player.getUuid(), next);
        Sounds.click(player);
        sendStatus(player, next);
    }

    private static void clearSelection(Player player) {
        Pick pick = current(player);
        if (pick.first() != null || pick.second() != null) {
            Sounds.click(player);
        }
        Pick cleared = new Pick(pick.instance(), null, null, pick.shape());
        PICKS.put(player.getUuid(), cleared);
        sendStatus(player, cleared);
    }

    private static void openMenu(Player player) {
        House house = editable(player);
        if (house == null) {
            return;
        }
        new RegionsMenu(SandboxServices.engine(), house, null).display(player);
    }

    /** The block within reach the player looks at, or null when they look at the air. */
    private static BlockVec targetBlock(Player player) {
        Instance instance = player.getInstance();
        if (instance == null) {
            return null;
        }
        Pos eye = player.getPosition().add(0, player.getEyeHeight(), 0);
        Vec dir = eye.direction();
        for (double d = 0; d <= REACH; d += 0.1) {
            Vec at = eye.asVec().add(dir.mul(d));
            BlockVec block = new BlockVec(at.blockX(), at.blockY(), at.blockZ());
            if (!instance.getBlock(block).isAir()) {
                return block;
            }
        }
        return null;
    }

    private static void sendStatus(Player player, Pick pick) {
        RegionBox box = pick.box();
        String line;
        if (box != null) {
            line = Strings.text(K + "status.ready", "color", pick.shape().color(), "shape", pick.shape().label(),
                    "x", box.maxX() - box.minX() + 1, "y", box.maxY() - box.minY() + 1, "z", box.maxZ() - box.minZ() + 1);
        } else if (pick.first() != null || pick.second() != null) {
            line = Strings.text(K + (pick.first() == null ? "status.need-first" : "status.need-second"),
                    "color", pick.shape().color(), "shape", pick.shape().label());
        } else {
            line = Strings.text(K + "status.empty", "color", pick.shape().color(), "shape", pick.shape().label());
        }
        player.sendActionBar(MiniText.mm(line));
    }

    private static void tick() {
        ticks++;
        for (Player player : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
            if (!holds(player) || houses == null) {
                continue;
            }
            House house = houses.byInstance(player.getInstance());
            // Region outlines show the plot's hidden layout, so only those who may edit regions see them.
            if (house == null || !Access.can(player, Capability.SCRIPTING)) {
                continue;
            }
            Pick pick = current(player);
            List<ParticlePacket> packets = new ArrayList<>();
            preview(packets, pick);
            for (Region region : house.regions().snapshot()) {
                for (RegionBox box : region.boxes) {
                    if (packets.size() >= TOTAL_POINTS) {
                        break;
                    }
                    if (near(box, player.getPosition())) {
                        RegionOutline.draw(box, REGION_POINTS, point -> packets.add(dust(point, OTHER, 0.7f)));
                    }
                }
            }
            for (ParticlePacket packet : packets) {
                player.sendPacket(packet);
            }
            if (ticks % ACTIONBAR_EVERY == 0) {
                sendStatus(player, pick);
            }
        }
    }

    private static void preview(List<ParticlePacket> out, Pick pick) {
        RegionBox box = pick.box();
        if (box != null) {
            if (box.effectiveShape() != RegionShape.CUBOID) {
                RegionOutline.draw(box.withShape(RegionShape.CUBOID), REGION_POINTS,
                        point -> out.add(dust(point, BOUNDS, 0.6f)));
            }
            Color color = new Color(Integer.parseInt(pick.shape().color().substring(1), 16));
            RegionOutline.draw(box, SELECTION_POINTS, point -> out.add(dust(point, color, 1.2f)));
        }
        for (BlockVec corner : new BlockVec[]{pick.first(), pick.second()}) {
            if (corner != null) {
                RegionOutline.draw(RegionBox.of(corner, corner), 60, point -> out.add(dust(point, CORNER, 0.9f)));
            }
        }
    }

    private static boolean near(RegionBox box, Pos at) {
        return at.x() > box.minX() - REGION_RANGE && at.x() < box.maxX() + REGION_RANGE
                && at.z() > box.minZ() - REGION_RANGE && at.z() < box.maxZ() + REGION_RANGE;
    }

    private static ParticlePacket dust(Vec at, Color color, float scale) {
        return new ParticlePacket(Particle.DUST.withProperties(color, scale), true, true,
                at.x(), at.y(), at.z(), 0f, 0f, 0f, 0f, 1);
    }
}
