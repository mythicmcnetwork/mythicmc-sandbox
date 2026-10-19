package com.mythicmc.sandboxmc.npc;

import com.google.gson.Gson;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.hologram.HologramEntity;
import com.mythicmc.sandboxmc.house.EntitySnapshot;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.LivingEntity;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.event.player.PlayerBlockInteractEvent;
import net.minestom.server.event.player.PlayerEntityInteractEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.tag.Tag;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * The "picked-up entity" item shared by NPCs and holograms: an {@link EntitySnapshot} as JSON on a held item, rebuilt
 * where the item is right-clicked on a block.
 */
public final class EntityPickup {

    private static final Tag<String> DATA = Tag.String("sandbox_entity_pickup");
    // NPC pickups only: the house registry record this item is a handle to. Placement consumes it and refuses if it is
    // gone, so a recovered or creative-copied item can't place twice.
    private static final Tag<String> ORIGIN_OWNER = Tag.String("sandbox_pickup_owner");
    private static final Tag<Integer> ORIGIN_SLOT = Tag.Integer("sandbox_pickup_slot");
    private static final Tag<String> STORAGE_ID = Tag.String("sandbox_pickup_storage");
    private static final Gson GSON = new Gson();

    private EntityPickup() {
    }

    public static ItemStack of(LivingEntity entity, Material icon, String name, String... description) {
        String json = GSON.toJson(EntitySnapshot.of(entity));
        List<String> lore = new ArrayList<>(Arrays.asList(description));
        lore.add("");
        lore.add(Style.CTA + Style.smallCaps(Strings.text("npc.entity-pickup.place-hint")));
        ItemStack item = new ItemBuilder(icon).name(name).lore(lore).glow(true).build();
        return item.withTag(DATA, json);
    }

    /**
     * Binds a pickup to its house registry record ({@link com.mythicmc.sandboxmc.house.StoredNpcStore}); untagged
     * pickups (holograms, worldedit) place freely.
     */
    public static ItemStack tagStored(ItemStack item, UUID owner, int slot, String storageId) {
        return item.withTag(ORIGIN_OWNER, owner.toString())
                .withTag(ORIGIN_SLOT, slot)
                .withTag(STORAGE_ID, storageId);
    }

    public static void register() {
        MinecraftServer.getGlobalEventHandler().addListener(PlayerBlockInteractEvent.class, event -> {
            if (event.getHand() != PlayerHand.MAIN) {
                return;
            }
            Player player = event.getPlayer();
            ItemStack held = player.getItemInMainHand();
            String json = held.getTag(DATA);
            if (json == null) {
                return;
            }
            event.setCancelled(true);

            Instance instance = event.getInstance();
            EntitySnapshot snapshot = parse(json);
            if (instance == null || snapshot == null) {
                Sounds.fail(player);
                return;
            }

            // Consume a house-registered NPC's record first; if it is gone the NPC was recovered elsewhere, so refuse
            // rather than duplicate.
            if (!consumeRecord(held, player)) {
                return;
            }

            LivingEntity entity = snapshot.toLivingEntity();
            if (entity == null) {
                Msg.fail(player, Strings.text("npc.entity-pickup.unreadable"));
                return;
            }
            Pos pos = placement(event.getBlockPosition().relative(event.getBlockFace()), player);
            place(entity, instance, pos);

            consumeOne(player, held);
            Sounds.success(player);
            Msg.banner(player, Msg.SUCCESS, Strings.text("npc.entity-pickup.placed.banner"),
                    Strings.text("npc.entity-pickup.placed.detail"));
        });

        registerHologramLink();
    }

    /**
     * Right-click an NPC holding a hologram pickup hangs it above the NPC. Plain right-click only: sneak-right-click
     * opens the NPC editor.
     */
    private static void registerHologramLink() {
        MinecraftServer.getGlobalEventHandler().addListener(PlayerEntityInteractEvent.class, event -> {
            if (event.getHand() != PlayerHand.MAIN) {
                return;
            }
            if (!(event.getTarget() instanceof Npc npc)) {
                return;
            }
            Player player = event.getPlayer();
            if (player.isSneaking()) {
                return;
            }
            ItemStack held = player.getItemInMainHand();
            String json = held.getTag(DATA);
            if (json == null) {
                return;
            }
            EntitySnapshot snapshot = parse(json);
            if (snapshot == null || snapshot.hologram() == null) {
                return;
            }
            Instance instance = npc.getInstance();
            if (instance == null || !(snapshot.toEntity() instanceof HologramEntity holo)) {
                Sounds.fail(player);
                return;
            }
            holo.linkTo(npc);
            holo.setInstance(instance, npc.headAnchor()).thenRun(holo::placeHologram);

            consumeOne(player, held);
            Sounds.success(player);
            Msg.banner(player, Msg.SUCCESS, Strings.text("npc.entity-pickup.linked.banner"),
                    Strings.text("npc.entity-pickup.linked.detail", "entity", SpawnableEntities.prettyName(npc.getEntityType())));
        });
    }

    /**
     * Consumes this item's house registry record if it has one. True if placement may proceed; false (and the player is
     * told) when the record is already gone.
     */
    private static boolean consumeRecord(ItemStack held, Player player) {
        String storageId = held.getTag(STORAGE_ID);
        if (storageId == null) {
            return true;
        }
        House origin = resolveOrigin(held);
        if (origin == null) {
            return true; // origin house not loaded: can't verify, place best-effort
        }
        if (origin.storedNpcs().remove(storageId)) {
            return true;
        }
        Sounds.fail(player);
        Msg.cant(player, Strings.text("npc.entity-pickup.already-recovered"));
        return false;
    }

    private static House resolveOrigin(ItemStack held) {
        String owner = held.getTag(ORIGIN_OWNER);
        Integer slot = held.getTag(ORIGIN_SLOT);
        if (owner == null || slot == null) {
            return null;
        }
        try {
            return SandboxServices.houses().loadedHouse(UUID.fromString(owner), slot);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public static void place(LivingEntity entity, Instance instance, Pos pos) {
        if (entity instanceof HologramEntity holo) {
            entity.setInstance(instance, pos).thenRun(holo::placeHologram);
        } else {
            entity.setInstance(instance, pos);
        }
    }

    private static EntitySnapshot parse(String json) {
        try {
            return GSON.fromJson(json, EntitySnapshot.class);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static Pos placement(BlockVec base, Player player) {
        double x = base.x() + 0.5;
        double y = base.y();
        double z = base.z() + 0.5;
        double dx = player.getPosition().x() - x;
        double dz = player.getPosition().z() - z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        return new Pos(x, y, z, yaw, 0f);
    }

    private static void consumeOne(Player player, ItemStack held) {
        player.setItemInMainHand(held.amount() <= 1 ? ItemStack.AIR : held.withAmount(held.amount() - 1));
    }
}
