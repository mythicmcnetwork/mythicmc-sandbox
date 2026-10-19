package com.mythicmc.sandboxmc.house;

import com.mythicmc.sandboxmc.engine.NpcBehaviours;
import com.mythicmc.sandboxmc.core.hologram.Hologram;
import com.mythicmc.sandboxmc.decoration.Hangings;
import com.mythicmc.sandboxmc.decoration.ItemFrame;
import com.mythicmc.sandboxmc.decoration.Painting;
import com.mythicmc.sandboxmc.hologram.HologramEntity;
import com.mythicmc.sandboxmc.npc.Npc;
import com.mythicmc.sandboxmc.npc.NpcSkin;
import com.mythicmc.sandboxmc.util.Saves;
import net.kyori.adventure.nbt.TagStringIO;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.EquipmentSlot;
import net.minestom.server.entity.LivingEntity;
import net.minestom.server.entity.VillagerProfession;
import net.minestom.server.entity.metadata.other.PaintingVariant;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.registry.RegistryKey;
import net.minestom.server.utils.Direction;
import net.minestom.server.utils.Rotation;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record EntitySnapshot(
        String type,
        double x, double y, double z,
        float yaw, float pitch,
        float health,
        NpcData npc,
        List<String> hologram,
        String display,
        Hologram.Style hologramStyle,
        HangingData hanging,
        String hologramLink
) {

    /** The anchor is stored, not derived: an even-sided painting sits half a block off it. */
    public record HangingData(
            String facing,
            int anchorX, int anchorY, int anchorZ,
            String variant,
            String item,
            String rotation
    ) {
    }

    /** No invisible component: Gson drops the legacy "invisible" field, so a hidden NPC comes back visible once. */
    public record NpcData(
            boolean lookAtPlayer,
            boolean glow,
            String glowColor,
            boolean silent,
            boolean baby,
            int villagerTypeIndex,
            String villagerProfession,
            List<String> hologramLines,
            Map<String, String> equipment,  // EquipmentSlot name -> material key (no namespace)
            String skinMode,
            String skinTextures,
            String skinSignature,
            String skinUrl,
            String id,
            NpcBehaviours behaviours,
            String dialogueId,
            boolean noGravity,
            String variantId,
            String pose
    ) {
    }

    public static EntitySnapshot of(LivingEntity entity) {
        // A sitting NPC rides an invisible seat and reports the seat's position; saving that would raise the NPC on
        // every reload.
        Pos pos = entity instanceof Npc npc ? npc.groundPosition() : entity.getPosition();
        return new EntitySnapshot(
                entity.getEntityType().key().asString(),
                pos.x(), pos.y(), pos.z(), pos.yaw(), pos.pitch(),
                entity.getHealth(),
                entity instanceof Npc npc ? npcData(npc) : null,
                entity instanceof HologramEntity holo ? holo.hologram().lines() : null,
                null,
                entity instanceof HologramEntity holo ? holo.hologram().style() : null,
                null,
                entity instanceof HologramEntity holo ? holo.linkedNpcId() : null);
    }

    public static EntitySnapshot ofHanging(Entity entity) {
        Pos pos = entity.getPosition();
        HangingData data;
        if (entity instanceof Painting painting) {
            BlockVec anchor = painting.anchor();
            data = new HangingData(painting.facing().name(),
                    anchor.blockX(), anchor.blockY(), anchor.blockZ(),
                    painting.variant().name(), null, null);
        } else {
            ItemFrame frame = (ItemFrame) entity;
            BlockVec anchor = frame.anchor();
            Rotation rotation = frame.rotation();
            data = new HangingData(frame.facing().name(),
                    anchor.blockX(), anchor.blockY(), anchor.blockZ(),
                    null, encodeItem(frame.item()), rotation == null ? null : rotation.name());
        }
        return new EntitySnapshot(entity.getEntityType().key().asString(),
                pos.x(), pos.y(), pos.z(), pos.yaw(), pos.pitch(),
                0f, null, null, null, null, data, null);
    }

    private static String encodeItem(ItemStack item) {
        if (item == null || item.isAir()) {
            return null;
        }
        try {
            return TagStringIO.tagStringIO().asString(item.toItemNBT());
        } catch (IOException unwritable) {
            return null;
        }
    }

    private static ItemStack decodeItem(String snbt) {
        if (snbt == null || snbt.isBlank()) {
            return ItemStack.AIR;
        }
        try {
            return ItemStack.fromItemNBT(TagStringIO.tagStringIO().asCompound(snbt));
        } catch (IOException | RuntimeException unreadable) {
            return ItemStack.AIR;
        }
    }

    private static NpcData npcData(Npc npc) {
        Map<String, String> equipment = new LinkedHashMap<>();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack item = npc.getEquipment(slot);
            if (item != null && !item.isAir()) {
                equipment.put(slot.name(), item.material().key().value());
            }
        }
        NpcSkin skin = npc.skin();
        String glowColor = npc.glowColor() == null ? null : NamedTextColor.NAMES.key(npc.glowColor());
        return new NpcData(npc.lookAtPlayer(), npc.glow(), glowColor, npc.silent(), npc.baby(),
                npc.villagerTypeIndex(), npc.villagerProfession().key().asString(),
                // Kept only to read and migrate legacy NPC hologram lines.
                null, equipment,
                skin.mode().name(), skin.textures(), skin.signature(), skin.url(),
                npc.engineId(), npc.behaviours(), npc.dialogueId(), npc.noGravity(), npc.variantId(),
                npc.pose().name());
    }

    /** Hologram lines only render once the caller places it and calls placeHologram(). */
    public Entity toEntity() {
        EntityType entityType = EntityType.fromKey(type);
        // A saved Axiom display is not rebuilt; HouseEntityStore keeps the row.
        if (display != null) {
            return null;
        }
        if (hanging != null) {
            return toHanging(entityType);
        }
        if (hologram != null) {
            HologramEntity holo = new HologramEntity();
            // Style before lines: setLines renders, so styling afterwards pushes a second metadata update.
            holo.hologram().style(hologramStyle);
            holo.hologram().setLines(hologram);
            if (hologramLink != null) {
                // The NPC may not be in the world yet; the hologram resolves it by id later.
                holo.linkFromSave(hologramLink);
            }
            return holo;
        }
        if (npc == null) {
            LivingEntity entity = new LivingEntity(entityType);
            entity.setHealth(health);
            return entity;
        }

        Npc entity = new Npc(entityType);
        entity.setHealth(health);
        entity.lookAtPlayer(npc.lookAtPlayer());
        entity.glow(npc.glow());
        if (npc.glowColor() != null) {
            entity.glowColor(NamedTextColor.NAMES.value(npc.glowColor()));
        }
        entity.silent(npc.silent());
        entity.noGravity(npc.noGravity());
        entity.baby(npc.baby());
        entity.villagerType(npc.villagerTypeIndex());
        entity.variant(npc.variantId());
        if (npc.villagerProfession() != null) {
            VillagerProfession profession = VillagerProfession.fromKey(npc.villagerProfession());
            if (profession != null) {
                entity.villagerProfession(profession);
            }
        }
        if (npc.equipment() != null) {
            npc.equipment().forEach((slot, key) -> {
                Material material = Material.fromKey("minecraft:" + key);
                if (material != null) {
                    entity.setEquipment(EquipmentSlot.valueOf(slot), ItemStack.of(material));
                }
            });
        }
        entity.skin(NpcSkin.restore(npc.skinMode(), npc.skinTextures(), npc.skinSignature(), npc.skinUrl()));
        if (npc.id() != null) {
            entity.engineId(npc.id());
        }
        entity.behaviours(npc.behaviours() != null ? npc.behaviours() : new NpcBehaviours());
        entity.dialogueId(npc.dialogueId());
        if (npc.pose() != null) {
            try {
                entity.pose(net.minestom.server.entity.EntityPose.valueOf(npc.pose()));
            } catch (IllegalArgumentException unknownPose) {
                // leave it standing
            }
        }
        return entity;
    }

    /** Null drops that one decoration instead of failing the plot load. */
    private Entity toHanging(EntityType entityType) {
        Direction facing = direction(hanging.facing());
        if (facing == null || entityType == null) {
            return null;
        }
        BlockVec anchor = new BlockVec(hanging.anchorX(), hanging.anchorY(), hanging.anchorZ());
        if (entityType == EntityType.PAINTING) {
            RegistryKey<PaintingVariant> variant = Hangings.variantKey(hanging.variant());
            return variant == null ? null : new Painting(variant, facing, anchor);
        }
        ItemFrame frame = new ItemFrame(entityType == EntityType.GLOW_ITEM_FRAME, facing, anchor);
        frame.item(decodeItem(hanging.item()));
        Rotation rotation = rotation(hanging.rotation());
        if (rotation != null) {
            frame.rotation(rotation);
        }
        return frame;
    }

    private static Direction direction(String name) {
        if (name == null) {
            return null;
        }
        try {
            return Direction.valueOf(name);
        } catch (IllegalArgumentException unknown) {
            return null;
        }
    }

    private static Rotation rotation(String name) {
        if (name == null) {
            return null;
        }
        try {
            return Rotation.valueOf(name);
        } catch (IllegalArgumentException unknown) {
            return null;
        }
    }

    /** Null for a saved display or an unrebuildable row; callers treat that as nothing to place. */
    public LivingEntity toLivingEntity() {
        return toEntity() instanceof LivingEntity living ? living : null;
    }

    public Pos position() {
        return new Pos(x, y, z, yaw, pitch);
    }

    /** Players and the NPC sit-seat armor stand must never be persisted. */
    public static boolean isStorable(Entity entity) {
        return entity instanceof LivingEntity
                && !(entity instanceof net.minestom.server.entity.Player)
                && !Boolean.TRUE.equals(entity.getTag(Npc.SEAT_TAG))
                && !entity.isRemoved();
    }

    public static boolean isHanging(Entity entity) {
        return Hangings.isHanging(entity) && !entity.isRemoved();
    }

    /**
     * Null also when snapshotting fails, so one broken NPC costs only itself, not the whole entity sidecar (written
     * before the chunks, so the block save too).
     */
    public static EntitySnapshot capture(Entity entity) {
        if (isStorable(entity)) {
            return Saves.value(describe(entity), () -> of((LivingEntity) entity), null);
        }
        if (isHanging(entity)) {
            return Saves.value(describe(entity), () -> ofHanging(entity), null);
        }
        return null;
    }

    private static String describe(Entity entity) {
        Pos pos = entity.getPosition();
        return "capture " + entity.getEntityType().key().asString()
                + " at " + (int) pos.x() + "," + (int) pos.y() + "," + (int) pos.z();
    }
}
