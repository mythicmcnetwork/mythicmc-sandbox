package com.mythicmc.sandboxmc.worldgen;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.Behaviour;
import com.mythicmc.sandboxmc.engine.ConditionInstance;
import com.mythicmc.sandboxmc.engine.MatchMode;
import com.mythicmc.sandboxmc.engine.NpcBehaviours;
import com.mythicmc.sandboxmc.engine.TriggerInstance;
import com.mythicmc.sandboxmc.house.EntitySnapshot;
import com.mythicmc.sandboxmc.npc.dialogue.Dialogue;
import com.mythicmc.sandboxmc.worldedit.Clipboard;
import net.minestom.server.MinecraftServer;
import net.minestom.server.instance.block.Block;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A {@code .sdec} must survive write then read with every layer identical: stateful blocks, a signed-skin NPC with
 * behaviour, dialogue, function, stat keys and block-entity NBT.
 */
class DecorationIORoundTripTest {

    @BeforeAll
    static void initRegistries() {
        // init() loads the registries without binding a port.
        try {
            MinecraftServer.init();
        } catch (IllegalStateException alreadyInitialised) {
            // a prior test in the same JVM already initialised the server
        }
    }

    @Test
    void roundTripsEveryLayer(@TempDir Path dir) throws Exception {
        Decoration original = sample();
        Path file = dir.resolve("ruins.sdec");

        DecorationIO.write(file, original);
        Decoration read = DecorationIO.read(file);

        assertManifest(original.manifest, read.manifest);
        assertBlocks(original.blocks, read.blocks);
        assertBundle(original.bundle, read.bundle);
    }

    private static Decoration sample() {
        int dx = 3, dy = 2, dz = 2;
        Block sign = Block.OAK_SIGN.withProperty("rotation", "5");
        Block[] cells = new Block[dx * dy * dz];
        for (int i = 0; i < cells.length; i++) {
            cells[i] = switch (i % 3) {
                case 0 -> Block.AIR;
                case 1 -> Block.STONE;
                default -> sign;
            };
        }
        Clipboard blocks = Clipboard.of(dx, dy, dz, -1, 0, 2, cells);

        DecorationManifest manifest = new DecorationManifest();
        manifest.id = "ruins";
        manifest.name = "Old Ruins";
        manifest.authorUuid = "00000000-0000-0000-0000-000000000001";
        manifest.authorName = "Builder";
        manifest.createdMillis = 1_700_000_000_000L;
        manifest.dx = dx;
        manifest.dy = dy;
        manifest.dz = dz;
        manifest.ox = -1;
        manifest.oy = 0;
        manifest.oz = 2;
        Placement p = manifest.placement;
        p.biomeAffinity.put("forest", 3);
        p.biomeAffinity.put("plains", 1);
        p.chance = 0.25;
        p.count = 2;
        p.spacing = 16;
        p.vertical = Placement.Vertical.UNDERGROUND;
        p.conform = Placement.Conform.FOUNDATION;
        p.placeOn.add("minecraft:grass_block");
        p.placeOn.add("minecraft:dirt");
        p.rotations.addAll(List.of(0, 90, 180, 270));
        p.allowMirror = true;

        DecorationBundle bundle = new DecorationBundle();
        bundle.entities.add(npc());
        bundle.dialogues.put("greeter", dialogue());
        bundle.functions.put("reward", List.of(action("give_item", "item", "diamond")));
        bundle.statKeys.add("coins");
        bundle.statKeys.add("quest_done");
        bundle.blockEntities.put("0,0,0", "{Text1:'{\"text\":\"hi\"}'}");

        return new Decoration(manifest, blocks, bundle);
    }

    private static EntitySnapshot npc() {
        TriggerInstance trigger = new TriggerInstance("on_interact", new JsonObject());
        JsonObject statParams = new JsonObject();
        statParams.addProperty("key", "quest_done");
        statParams.addProperty("op", ">=");
        statParams.addProperty("value", 1);
        ConditionInstance condition = new ConditionInstance("stat_compare", statParams, true);

        Behaviour behaviour = new Behaviour();
        behaviour.trigger = trigger;
        behaviour.conditions.add(condition);
        behaviour.match = MatchMode.ANY;
        behaviour.onPass.add(action("open_dialogue", "dialogue", "greeter"));
        behaviour.onFail.add(action("call_function", "name", "reward"));
        NpcBehaviours behaviours = new NpcBehaviours();
        behaviours.behaviours.add(behaviour);

        EntitySnapshot.NpcData npc = new EntitySnapshot.NpcData(
                true, true, "red", false, false,
                0, "minecraft:none", List.of("&aGuide"), java.util.Map.of("HELMET", "diamond_helmet"),
                "CUSTOM", "dGV4dHVyZXM=", "c2lnbmF0dXJl", "https://textures.minecraft.net/x",
                "engine-1", behaviours, "greeter", true, null, "SNEAKING");

        // x/y/z are anchor-relative offsets here, not absolute world coords (see DecorationBundle).
        return new EntitySnapshot("minecraft:player", 1.0, 0.0, 1.0, 90f, 0f, 20f, npc, null, null,
                null, null, null);
    }

    private static Dialogue dialogue() {
        Dialogue d = new Dialogue("greeter");
        d.addNode("hi").text = "&aHello, traveller!";
        return d;
    }

    private static ActionInstance action(String typeId, String key, String value) {
        JsonObject params = new JsonObject();
        params.addProperty(key, value);
        return new ActionInstance(typeId, params);
    }

    private static void assertManifest(DecorationManifest a, DecorationManifest b) {
        assertEquals(a.id, b.id);
        assertEquals(a.name, b.name);
        assertEquals(a.authorUuid, b.authorUuid);
        assertEquals(a.authorName, b.authorName);
        assertEquals(a.createdMillis, b.createdMillis);
        assertEquals(a.dx, b.dx);
        assertEquals(a.dy, b.dy);
        assertEquals(a.dz, b.dz);
        assertEquals(a.ox, b.ox);
        assertEquals(a.oy, b.oy);
        assertEquals(a.oz, b.oz);
        Placement pa = a.placement, pb = b.placement;
        assertEquals(pa.biomeAffinity, pb.biomeAffinity);
        assertEquals(pa.chance, pb.chance);
        assertEquals(pa.count, pb.count);
        assertEquals(pa.spacing, pb.spacing);
        assertEquals(pa.vertical, pb.vertical);
        assertEquals(pa.conform, pb.conform);
        assertEquals(pa.placeOn, pb.placeOn);
        assertEquals(pa.rotations, pb.rotations);
        assertEquals(pa.allowMirror, pb.allowMirror);
    }

    private static void assertBlocks(Clipboard a, Clipboard b) {
        assertEquals(a.dx, b.dx);
        assertEquals(a.dy, b.dy);
        assertEquals(a.dz, b.dz);
        assertEquals(a.ox, b.ox);
        assertEquals(a.oy, b.oy);
        assertEquals(a.oz, b.oz);
        for (int i = 0; i < a.dx; i++) {
            for (int j = 0; j < a.dy; j++) {
                for (int k = 0; k < a.dz; k++) {
                    assertEquals(a.at(i, j, k).state(), b.at(i, j, k).state(),
                            "block mismatch at " + i + "," + j + "," + k);
                }
            }
        }
    }

    private static void assertBundle(DecorationBundle a, DecorationBundle b) {
        assertEquals(1, b.entities.size());
        EntitySnapshot ea = a.entities.get(0), eb = b.entities.get(0);
        assertEquals(ea.type(), eb.type());
        assertEquals(ea.x(), eb.x());
        assertEquals(ea.y(), eb.y());
        assertEquals(ea.z(), eb.z());
        assertEquals(ea.yaw(), eb.yaw());
        assertEquals(ea.health(), eb.health());
        EntitySnapshot.NpcData na = ea.npc(), nb = eb.npc();
        assertNotNull(nb);
        assertEquals(na.glowColor(), nb.glowColor());
        assertEquals(na.skinMode(), nb.skinMode());
        assertEquals(na.skinTextures(), nb.skinTextures());
        assertEquals(na.skinSignature(), nb.skinSignature());
        assertEquals(na.equipment(), nb.equipment());
        assertEquals(na.id(), nb.id());

        Behaviour bba = na.behaviours().behaviours.get(0);
        Behaviour bbb = nb.behaviours().behaviours.get(0);
        assertEquals(bba.trigger.typeId, bbb.trigger.typeId);
        assertEquals(bba.match, bbb.match);
        assertEquals(bba.conditions.get(0).typeId, bbb.conditions.get(0).typeId);
        assertEquals(bba.conditions.get(0).invert, bbb.conditions.get(0).invert);
        assertEquals("quest_done", bbb.conditions.get(0).params.get("key").getAsString());
        assertEquals("greeter", bbb.onPass.get(0).params.get("dialogue").getAsString());
        assertEquals("call_function", bbb.onFail.get(0).typeId);

        Dialogue da = b.dialogues.get("greeter");
        assertNotNull(da);
        assertEquals("hi", da.startNode);
        assertEquals("&aHello, traveller!", da.nodes().get("hi").text);

        List<ActionInstance> fn = b.functions.get("reward");
        assertNotNull(fn);
        assertEquals("give_item", fn.get(0).typeId);
        assertEquals("diamond", fn.get(0).params.get("item").getAsString());

        assertEquals(a.statKeys, b.statKeys);
        assertEquals(a.blockEntities, b.blockEntities);
        assertTrue(b.blockEntities.containsKey("0,0,0"));
    }
}
