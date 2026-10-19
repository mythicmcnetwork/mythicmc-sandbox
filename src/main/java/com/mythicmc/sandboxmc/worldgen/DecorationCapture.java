package com.mythicmc.sandboxmc.worldgen;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.Behaviour;
import com.mythicmc.sandboxmc.engine.ConditionInstance;
import com.mythicmc.sandboxmc.engine.NpcBehaviours;
import com.mythicmc.sandboxmc.engine.function.FunctionStore;
import com.mythicmc.sandboxmc.house.EntitySnapshot;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.npc.dialogue.Dialogue;
import com.mythicmc.sandboxmc.npc.dialogue.DialogueNode;
import com.mythicmc.sandboxmc.npc.dialogue.DialogueOption;
import com.mythicmc.sandboxmc.npc.dialogue.DialogueStore;
import com.mythicmc.sandboxmc.region.RegionBox;
import com.mythicmc.sandboxmc.worldedit.Clipboard;
import net.kyori.adventure.nbt.TagStringIO;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.LivingEntity;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Runs on the caller's tick thread, so the selection is volume-capped like a WorldEdit edit. The closure walk copies
 * referenced dialogues, functions and stat keys into the bundle, which is what makes a decoration portable.
 */
public final class DecorationCapture {

    private static final Logger LOGGER = LoggerFactory.getLogger(DecorationCapture.class);

    public static final long MAX_VOLUME = 250_000;

    private static final Set<String> STAT_ACTIONS =
            Set.of("set_stat", "add_stat", "set_global_stat", "add_global_stat");
    private static final Set<String> STAT_CONDITIONS =
            Set.of("stat_compare", "global_stat_compare", "stat_between", "has_stat");

    private DecorationCapture() {
    }

    public record Captured(Clipboard blocks, DecorationBundle bundle) {
    }

    /** Anchors on the box min corner, so relative coordinates are worldPos - min. */
    public static Captured capture(House house, RegionBox box,
                                   DialogueStore dialogues, FunctionStore functions) {
        Instance instance = house.instance();
        BlockVec min = new BlockVec(box.minX(), box.minY(), box.minZ());
        BlockVec max = new BlockVec(box.maxX(), box.maxY(), box.maxZ());

        Clipboard blocks = Clipboard.capture(instance, min, max, min);
        DecorationBundle bundle = new DecorationBundle();

        captureEntities(instance, box, min, bundle);
        captureBlockEntities(instance, box, min, bundle);
        resolveClosure(house, dialogues, functions, bundle);

        return new Captured(blocks, bundle);
    }

    private static void captureEntities(Instance instance, RegionBox box, BlockVec min,
                                        DecorationBundle bundle) {
        for (Entity entity : instance.getEntities()) {
            if (!EntitySnapshot.isStorable(entity) || !box.contains(entity.getPosition())) {
                continue;
            }
            EntitySnapshot abs = EntitySnapshot.of((LivingEntity) entity);
            bundle.entities.add(new EntitySnapshot(
                    abs.type(),
                    abs.x() - min.blockX(), abs.y() - min.blockY(), abs.z() - min.blockZ(),
                    abs.yaw(), abs.pitch(), abs.health(),
                    abs.npc(), abs.hologram(), abs.display(), abs.hologramStyle(), abs.hanging(),
                    abs.hologramLink()));
        }
    }

    private static void captureBlockEntities(Instance instance, RegionBox box, BlockVec min,
                                             DecorationBundle bundle) {
        TagStringIO snbt = TagStringIO.tagStringIO();
        for (int x = box.minX(); x <= box.maxX(); x++) {
            for (int y = box.minY(); y <= box.maxY(); y++) {
                for (int z = box.minZ(); z <= box.maxZ(); z++) {
                    Block block = instance.getBlock(x, y, z);
                    if (!block.hasNbt()) {
                        continue;
                    }
                    try {
                        String key = (x - min.blockX()) + "," + (y - min.blockY()) + "," + (z - min.blockZ());
                        bundle.blockEntities.put(key, snbt.asString(block.nbt()));
                    } catch (IOException | RuntimeException e) {
                        LOGGER.warn("Skipped block-entity NBT at {},{},{}: {}", x, y, z, e.getMessage());
                    }
                }
            }
        }
    }

    private static void resolveClosure(House house, DialogueStore dialogues, FunctionStore functions,
                                       DecorationBundle bundle) {
        Set<String> statKeys = new LinkedHashSet<>();
        Deque<String> dialogueQueue = new ArrayDeque<>();
        Deque<String> functionQueue = new ArrayDeque<>();
        Set<String> seenDialogues = new LinkedHashSet<>();
        Set<String> seenFunctions = new LinkedHashSet<>();

        for (EntitySnapshot entity : bundle.entities) {
            EntitySnapshot.NpcData npc = entity.npc();
            if (npc == null) {
                continue;
            }
            queue(dialogueQueue, seenDialogues, npc.dialogueId());
            NpcBehaviours behaviours = npc.behaviours();
            if (behaviours != null && behaviours.behaviours != null) {
                for (Behaviour b : behaviours.behaviours) {
                    scanConditions(b.conditions, statKeys);
                    scanActions(b.onPass, dialogueQueue, seenDialogues, functionQueue, seenFunctions, statKeys);
                    scanActions(b.onFail, dialogueQueue, seenDialogues, functionQueue, seenFunctions, statKeys);
                }
            }
        }

        while (!dialogueQueue.isEmpty() || !functionQueue.isEmpty()) {
            while (!dialogueQueue.isEmpty()) {
                String id = dialogueQueue.poll();
                Dialogue dialogue = dialogues.get(house, id);
                if (dialogue == null) {
                    continue;
                }
                bundle.dialogues.put(id, dialogue);
                for (DialogueNode node : dialogue.nodes().values()) {
                    for (DialogueOption option : node.options()) {
                        scanConditions(option.showConditions(), statKeys);
                        scanActions(option.actions(), dialogueQueue, seenDialogues,
                                functionQueue, seenFunctions, statKeys);
                    }
                }
            }
            while (!functionQueue.isEmpty()) {
                String name = functionQueue.poll();
                List<ActionInstance> body = functions.get(house, name);
                if (body == null) {
                    continue;
                }
                bundle.functions.put(name, body);
                scanActions(body, dialogueQueue, seenDialogues, functionQueue, seenFunctions, statKeys);
            }
        }

        bundle.statKeys = new ArrayList<>(statKeys);
    }

    private static void scanActions(List<ActionInstance> actions,
                                    Deque<String> dialogueQueue, Set<String> seenDialogues,
                                    Deque<String> functionQueue, Set<String> seenFunctions,
                                    Set<String> statKeys) {
        if (actions == null) {
            return;
        }
        for (ActionInstance action : actions) {
            if (action == null || action.typeId == null) {
                continue;
            }
            switch (action.typeId) {
                case "open_dialogue" -> queue(dialogueQueue, seenDialogues, str(action.params, "dialogue"));
                case "call_function" -> queue(functionQueue, seenFunctions, str(action.params, "name"));
                default -> {
                    if (STAT_ACTIONS.contains(action.typeId)) {
                        addKey(statKeys, str(action.params, "key"));
                    }
                }
            }
        }
    }

    private static void scanConditions(List<ConditionInstance> conditions, Set<String> statKeys) {
        if (conditions == null) {
            return;
        }
        for (ConditionInstance condition : conditions) {
            if (condition != null && condition.typeId != null && STAT_CONDITIONS.contains(condition.typeId)) {
                addKey(statKeys, str(condition.params, "key"));
            }
        }
    }

    private static void queue(Deque<String> queue, Set<String> seen, String id) {
        if (id != null && !id.isBlank() && seen.add(id)) {
            queue.add(id);
        }
    }

    private static void addKey(Set<String> keys, String key) {
        if (key != null && !key.isBlank()) {
            keys.add(key);
        }
    }

    private static String str(JsonObject params, String key) {
        if (params != null && params.has(key) && params.get(key).isJsonPrimitive()) {
            return params.get(key).getAsString();
        }
        return null;
    }
}
