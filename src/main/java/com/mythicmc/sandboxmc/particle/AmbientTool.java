package com.mythicmc.sandboxmc.particle;

import com.google.gson.Gson;
import com.mythicmc.sandboxmc.bounds.WorldBoundsService;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.player.PlayerBlockBreakEvent;
import net.minestom.server.event.player.PlayerBlockInteractEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.tag.Tag;

/**
 * Handheld tool that places and removes world-anchored {@link ParticleType#AMBIENT} particles. Carries its own {@link
 * ParticleSpec} in a tag. Owner-gated; nodes persist on the house ({@link House#ambientParticles()}).
 */
public final class AmbientTool {

    static final Tag<Boolean> AMBIENT_TOOL = Tag.Boolean("sandbox_ambient_tool");
    static final Tag<String> AMBIENT_SPEC = Tag.String("sandbox_ambient_spec");
    static final Tag<Integer> AMBIENT_INTERVAL = Tag.Integer("sandbox_ambient_interval");

    private static final Gson GSON = new Gson();
    private static final int MAX_NODES = 300;
    private static final int MAX_PER_BLOCK = 60;
    private static final double REMOVE_RANGE_SQ = 2.0 * 2.0;

    private AmbientTool() {
    }

    public static ItemStack toolFor(ParticleSpec spec) {
        return toolFor(spec, 0);
    }

    public static ItemStack toolFor(ParticleSpec spec, int intervalSeconds) {
        int interval = Math.max(0, intervalSeconds);
        String timing = interval == 0 ? Strings.text("particle.ambient-tool.tool.timing-constant")
                : Strings.text("particle.ambient-tool.tool.timing-interval", "interval", interval);
        return new ItemBuilder(Material.fromKey("minecraft:blaze_rod"))
                .name(Strings.text("particle.ambient-tool.tool.name"))
                .lore(
                        Style.LORE + Strings.text("particle.ambient-tool.tool.carries",
                                "particle", ParticleTypePicker.prettyName(spec.particle)),
                        Style.LORE + Strings.text("particle.ambient-tool.tool.shows", "timing", timing),
                        "",
                        Style.LORE + Strings.text("particle.ambient-tool.tool.right-click") + " &8- "
                                + Style.LORE + Strings.text("particle.ambient-tool.tool.place-here"),
                        Style.LORE + Strings.text("particle.ambient-tool.tool.left-click") + " &8- "
                                + Style.LORE + Strings.text("particle.ambient-tool.tool.remove-nearest"),
                        "",
                        Style.CTA + Strings.text("particle.ambient-tool.tool.cta"))
                .glow(true)
                .build()
                .withTag(AMBIENT_TOOL, true)
                .withTag(AMBIENT_SPEC, GSON.toJson(spec))
                .withTag(AMBIENT_INTERVAL, interval);
    }

    public static void register(HouseManager houses) {
        GlobalEventHandler events = MinecraftServer.getGlobalEventHandler();

        events.addListener(PlayerBlockInteractEvent.class, event -> {
            if (event.getHand() != PlayerHand.MAIN) {
                return;
            }
            Player player = event.getPlayer();
            ItemStack held = player.getItemInMainHand();
            if (!held.hasTag(AMBIENT_TOOL)) {
                return;
            }
            event.setCancelled(true);
            place(player, held, event.getBlockPosition(), event.getCursorPosition(), event.getInstance(), houses);
        });

        events.addListener(PlayerBlockBreakEvent.class, event -> {
            Player player = event.getPlayer();
            if (!player.getItemInMainHand().hasTag(AMBIENT_TOOL)) {
                return;
            }
            event.setCancelled(true);
            remove(player, event.getBlockPosition(), event.getInstance(), houses);
        });
    }

    private static void place(Player player, ItemStack tool, Point block, Point cursor,
                              Instance instance, HouseManager houses) {
        House house = houses.byInstance(instance);
        if (house == null || !Access.can(player, Capability.DECOR)) {
            fail(player, "CAN'T", Strings.text("particle.ambient-tool.place.not-owner"));
            return;
        }
        AmbientParticleStore store = house.ambientParticles();
        if (store.count() >= MAX_NODES) {
            fail(player, "CAN'T", Strings.text("particle.ambient-tool.place.limit", "max", MAX_NODES));
            return;
        }
        ParticleSpec spec = specOf(tool);
        // Place at the precise cursor-hit point, not the block centre, so stacked nodes spread out. Clamp into the plot
        // bounds.
        Pos at = WorldBoundsService.clamp(instance, new Pos(
                block.blockX() + clamp01(cursor.x()),
                block.blockY() + clamp01(cursor.y()),
                block.blockZ() + clamp01(cursor.z())));
        // Count by the cell the node lands in (a top-face click lands in the cell above).
        int bx = (int) Math.floor(at.x()), by = (int) Math.floor(at.y()), bz = (int) Math.floor(at.z());
        if (store.countInBlock(bx, by, bz) >= MAX_PER_BLOCK) {
            fail(player, "CAN'T", Strings.text("particle.ambient-tool.place.block-full", "max", MAX_PER_BLOCK));
            return;
        }
        Integer interval = tool.getTag(AMBIENT_INTERVAL);
        store.add(new AmbientNode(spec, at.x(), at.y(), at.z(), interval == null ? 0 : Math.max(0, interval)));
        Sounds.success(player);
        Msg.success(player, Strings.text("particle.ambient-tool.place.added",
                "particle", ParticleTypePicker.prettyName(spec.particle),
                "count", store.count(), "max", MAX_NODES));
    }

    private static double clamp01(double v) {
        return Math.max(0.0, Math.min(1.0, v));
    }

    private static void remove(Player player, Point block, Instance instance, HouseManager houses) {
        House house = houses.byInstance(instance);
        if (house == null || !Access.can(player, Capability.DECOR)) {
            fail(player, "CAN'T", Strings.text("particle.ambient-tool.remove.not-owner"));
            return;
        }
        boolean removed = house.ambientParticles().removeNear(
                block.blockX() + 0.5, block.blockY() + 1.0, block.blockZ() + 0.5, REMOVE_RANGE_SQ);
        if (removed) {
            Sounds.click(player);
            Msg.success(player, Strings.text("particle.ambient-tool.remove.success"));
        } else {
            fail(player, "NOT FOUND", Strings.text("particle.ambient-tool.remove.not-found"));
        }
    }

    private static ParticleSpec specOf(ItemStack tool) {
        String json = tool.getTag(AMBIENT_SPEC);
        if (json != null) {
            try {
                ParticleSpec spec = GSON.fromJson(json, ParticleSpec.class);
                if (spec != null) {
                    return spec.copy();
                }
            } catch (RuntimeException ignored) {
            }
        }
        return ParticleCatalog.spec(ParticleCatalog.DEFAULT_ID);
    }

    private static void fail(Player player, String subject, String detailsMM) {
        Sounds.fail(player);
        Msg.fail(player, detailsMM);
    }
}
