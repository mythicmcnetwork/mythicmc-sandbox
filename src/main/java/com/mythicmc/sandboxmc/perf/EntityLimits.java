package com.mythicmc.sandboxmc.perf;

import com.mythicmc.sandboxmc.core.config.Env;
import com.mythicmc.sandboxmc.decoration.Hangings;
import com.mythicmc.sandboxmc.hologram.HologramEntity;
import com.mythicmc.sandboxmc.npc.Npc;

import net.minestom.server.entity.Entity;
import net.minestom.server.instance.Instance;

/**
 * Per-sandbox caps on NPCs, holograms and hanging decorations: they tick, path and are sent to every
 * viewer, so tens of thousands stall joining clients on "Loading terrain...". The numbers are a
 * ceiling on grief, not a measurement; /test npcs deliberately ignores them (see TestCommand). Only
 * new content is refused: EntitySnapshot restores without asking and picking up then replacing an
 * entity is not gated, so existing plots load whole.
 */
public final class EntityLimits {

    /** They tick and path, so this is the tighter of the two. Overridable with SANDBOX_MAX_NPCS. */
    public static final int MAX_NPCS = Env.getInt("SANDBOX_MAX_NPCS", 500);

    /** Overridable with SANDBOX_MAX_HOLOGRAMS. */
    public static final int MAX_HOLOGRAMS = Env.getInt("SANDBOX_MAX_HOLOGRAMS", 5_000);

    /**
     * Paintings and item frames share one budget (a fixed entity with a texture, sent to every
     * viewer), so filling one budget then the other is no dodge. Overridable with
     * SANDBOX_MAX_HANGINGS.
     */
    public static final int MAX_HANGINGS = Env.getInt("SANDBOX_MAX_HANGINGS", 300);

    private EntityLimits() {
    }

    public static int countNpcs(Instance instance) {
        return count(instance, Npc.class);
    }

    /**
     * An NPC's floating name is a plain Hologram owned by the NPC, not a HologramEntity, so NPCs never
     * spend the hologram budget.
     */
    public static int countHolograms(Instance instance) {
        return count(instance, HologramEntity.class);
    }

    public static boolean npcsFull(Instance instance) {
        return instance != null && countNpcs(instance) >= MAX_NPCS;
    }

    public static boolean hologramsFull(Instance instance) {
        return instance != null && countHolograms(instance) >= MAX_HOLOGRAMS;
    }

    public static int countHangings(Instance instance) {
        if (instance == null) {
            return 0;
        }
        int found = 0;
        for (Entity entity : instance.getEntities()) {
            if (Hangings.isHanging(entity)) {
                found++;
            }
        }
        return found;
    }

    public static boolean hangingsFull(Instance instance) {
        return instance != null && countHangings(instance) >= MAX_HANGINGS;
    }

    private static int count(Instance instance, Class<? extends Entity> type) {
        if (instance == null) {
            return 0;
        }
        int found = 0;
        for (Entity entity : instance.getEntities()) {
            if (type.isInstance(entity)) {
                found++;
            }
        }
        return found;
    }
}
