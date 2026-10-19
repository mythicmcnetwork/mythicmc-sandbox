package com.mythicmc.sandboxmc.hologram;

import com.mythicmc.sandboxmc.core.hologram.Hologram;
import com.mythicmc.sandboxmc.npc.Npc;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.LivingEntity;
import net.minestom.server.entity.metadata.other.ArmorStandMeta;
import net.minestom.server.entity.metadata.other.InteractionMeta;
import net.minestom.server.instance.Instance;

import java.util.HashMap;
import java.util.Map;

/**
 * A placed hologram: an invisible marker armor stand that owns a {@link Hologram}. Being a LivingEntity gets it persisted by the house (via EntitySnapshot, like {@link Npc}) and enumerable; distinct class so {@code instanceof HologramEntity} tells it from a plain armor stand.
 * The stand and text lines have no hitbox, so a separate transient {@link Hitbox} (Interaction entity) covers the line stack for the owner's shift-right-click (see {@code HologramListener}); rebuilt by {@link #placeHologram()}, kept in sync by {@link #syncHitbox()}.
 */
public class HologramEntity extends LivingEntity {

    private static final float HITBOX_WIDTH = 0.6f;

    /**
     * How long a linked hologram waits for its NPC to return before unlinking. A retyped NPC respawns a tick or two later and plot load places entities in file order, so both look like "NPC gone" briefly; unlinking on the first miss would detach every hologram on each load.
     */
    private static final int LINK_GRACE_TICKS = 60;

    private final Hologram hologram = new Hologram();
    private Hitbox hitbox;

    // Engine id of the NPC this hologram rides above (survives save, reload and retype), or null.
    private String linkedNpcId;
    private Npc linkedNpc;
    private int missingLinkTicks;

    public HologramEntity() {
        super(EntityType.ARMOR_STAND);
        ArmorStandMeta meta = (ArmorStandMeta) getEntityMeta();
        meta.setMarker(true);
        meta.setSmall(true);
        meta.setHasNoBasePlate(true);
        setInvisible(true);
        setNoGravity(true);
    }

    public Hologram hologram() {
        return hologram;
    }

    public String linkedNpcId() {
        return linkedNpcId;
    }

    public boolean isLinked() {
        return linkedNpcId != null;
    }

    public Npc linkedNpc() {
        return linkedNpc;
    }

    public void linkTo(Npc npc) {
        this.linkedNpcId = npc.engineId();
        this.linkedNpc = npc;
        this.missingLinkTicks = 0;
        followLinked(true);
    }

    public void linkFromSave(String npcEngineId) {
        this.linkedNpcId = npcEngineId;
    }

    /**
     * Detach and stay where the last follow left it: deleting an NPC never deletes a hologram, it sets it down.
     */
    public void unlink() {
        this.linkedNpcId = null;
        this.linkedNpc = null;
        this.missingLinkTicks = 0;
    }

    public static HologramEntity linkedTo(Npc npc) {
        Instance instance = npc.getInstance();
        if (instance == null || npc.engineId() == null) {
            return null;
        }
        for (Entity entity : instance.getEntities()) {
            if (entity instanceof HologramEntity holo && npc.engineId().equals(holo.linkedNpcId())) {
                return holo;
            }
        }
        return null;
    }

    /**
     * Every link in this instance by NPC engine id; cheaper than {@link #linkedTo} per row (a plot can hold 500 NPCs, so per-row sweeps make the NPC menu quadratic).
     */
    public static Map<String, HologramEntity> linksIn(Instance instance) {
        if (instance == null) {
            return Map.of();
        }
        Map<String, HologramEntity> links = new HashMap<>();
        for (Entity entity : instance.getEntities()) {
            if (entity instanceof HologramEntity holo && holo.linkedNpcId() != null) {
                links.putIfAbsent(holo.linkedNpcId(), holo);
            }
        }
        return links;
    }

    /**
     * Keeps a linked hologram above its NPC's head and resolves or drops the link as the NPC comes and goes. Runs off the hologram so {@code Npc} knows nothing about holograms.
     */
    @Override
    public void update(long time) {
        super.update(time);
        if (linkedNpcId == null) {
            return;
        }
        if (linkedNpc == null || linkedNpc.isRemoved()) {
            linkedNpc = resolveLink();
            if (linkedNpc == null) {
                // Retype and plot load look like a missing NPC briefly; only a link unresolved past the grace window is a real deletion.
                if (++missingLinkTicks > LINK_GRACE_TICKS) {
                    unlink();
                }
                return;
            }
            missingLinkTicks = 0;
        }
        followLinked(false);
    }

    private Npc resolveLink() {
        Instance instance = getInstance();
        if (instance == null) {
            return null;
        }
        for (Entity entity : instance.getEntities()) {
            if (entity instanceof Npc npc && linkedNpcId.equals(npc.engineId())) {
                return npc;
            }
        }
        return null;
    }

    private void followLinked(boolean force) {
        // linkTo runs before setInstance on the link-by-item path; placeHologram anchors it once in the world.
        if (linkedNpc == null || getInstance() == null) {
            return;
        }
        Pos anchor = linkedNpc.headAnchor();
        if (!force && getPosition().samePoint(anchor)) {
            return;
        }
        teleport(anchor);
        hologram.teleport(anchor);
        syncHitbox();
    }

    /**
     * Where the lines belong: the linked NPC's head, else this entity's position, so a linked hologram never renders a tick at its saved spot.
     */
    private Pos anchorPos() {
        return linkedNpc != null ? linkedNpc.headAnchor() : getPosition();
    }

    public void placeHologram() {
        Instance instance = getInstance();
        if (instance != null) {
            if (linkedNpcId != null && linkedNpc == null) {
                linkedNpc = resolveLink();
            }
            // Onto the head before the lines render, so a linked hologram never flashes at its saved position.
            if (linkedNpc != null) {
                teleport(anchorPos());
            }
            hologram.spawn(instance, anchorPos());
            hologram.onChange(this::syncHitbox);
            syncHitbox();
        }
    }

    private void syncHitbox() {
        Instance instance = getInstance();
        if (instance == null) {
            return;
        }
        float height = (float) hologram.stackHeight();
        if (height <= 0) {
            if (hitbox != null) {
                hitbox.remove();
                hitbox = null;
            }
            return;
        }
        if (hitbox == null) {
            hitbox = new Hitbox(this);
            hitbox.setInstance(instance, getPosition());
        } else {
            hitbox.teleport(getPosition());
        }
        hitbox.size(HITBOX_WIDTH, height);
    }

    @Override
    public void remove() {
        if (hitbox != null) {
            hitbox.remove();
            hitbox = null;
        }
        hologram.remove();
        super.remove();
    }

    /**
     * Invisible Interaction entity whose width/height is the click hitbox; holds a back-reference to its {@link HologramEntity} so the interact listener can resolve the click.
     */
    public static final class Hitbox extends Entity {

        private final HologramEntity owner;

        Hitbox(HologramEntity owner) {
            super(EntityType.INTERACTION);
            this.owner = owner;
            ((InteractionMeta) getEntityMeta()).setResponse(true);
            setNoGravity(true);
        }

        public HologramEntity owner() {
            return owner;
        }

        void size(float width, float height) {
            InteractionMeta meta = (InteractionMeta) getEntityMeta();
            meta.setWidth(width);
            meta.setHeight(height);
        }
    }
}
