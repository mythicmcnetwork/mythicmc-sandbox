package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.house.EntitySnapshot;
import com.mythicmc.sandboxmc.npc.dialogue.Dialogue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Engine content captured inside a decoration's box that the .sbp block layer does not store, copied by value at
 * capture so editing the source never changes placed instances. It carries the transitive closure (NPC behaviours
 * reference dialogues and functions by id, and those live in per-house stores); placement re-installs them and
 * registers statKeys.
 */
public final class DecorationBundle {

    /**
     * Reuses EntitySnapshot, but x/y/z are anchor-relative (offset from the decoration min corner); stamping adds the
     * origin and rotation back.
     */
    public List<EntitySnapshot> entities = new ArrayList<>();

    public Map<String, Dialogue> dialogues = new LinkedHashMap<>();

    public Map<String, List<ActionInstance>> functions = new LinkedHashMap<>();

    public List<String> statKeys = new ArrayList<>();

    /**
     * Block-entity NBT (sign text, loot, banners, spawners) keyed "relX,relY,relZ" to SNBT, re-applied after
     * stamping.
     */
    public Map<String, String> blockEntities = new LinkedHashMap<>();
}
