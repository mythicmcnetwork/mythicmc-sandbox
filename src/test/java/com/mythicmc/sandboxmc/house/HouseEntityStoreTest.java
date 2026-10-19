package com.mythicmc.sandboxmc.house;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Entity sidecar: round-trip, reading the old shape, and the two size optimisations, which fail silently when broken. */
class HouseEntityStoreTest {

    private static final String DISPLAY_NBT =
            "{id:\"minecraft:block_display\",data:{block_state:{Name:\"minecraft:stone\"},"
                    + "transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],"
                    + "scale:[1f,1f,1f],translation:[0f,0f,0f]},brightness:{sky:15,block:15}}}";

    private static EntitySnapshot display(double x, String nbt) {
        return new EntitySnapshot("minecraft:block_display", x, 64, 0, 0f, 0f, 0f, null, null, nbt,
                null, null, null);
    }

    @Test
    void displaysRoundTripThroughThePalette() {
        Path dir = tempDir();
        HouseEntityStore store = new HouseEntityStore(dir);

        List<EntitySnapshot> written = new ArrayList<>();
        for (int i = 0; i < 500; i++) {
            written.add(display(i, DISPLAY_NBT));
        }
        store.write(written);

        List<EntitySnapshot> read = new HouseEntityStore(dir).load();
        assertEquals(500, read.size(), "every display must come back");
        assertEquals(DISPLAY_NBT, read.getFirst().display(), "and with its NBT resolved, not a #reference");
        assertEquals(499.0, read.getLast().x(), "positions are per entity, not shared with the palette");
    }

    @Test
    void identicalDisplaysAreStoredOnce() throws Exception {
        Path dir = tempDir();
        HouseEntityStore store = new HouseEntityStore(dir);

        List<EntitySnapshot> many = new ArrayList<>();
        for (int i = 0; i < 500; i++) {
            many.add(display(i, DISPLAY_NBT));
        }
        store.write(many);

        // Assert the mechanism, not a size ratio, which would move with every record field.
        String json = Files.readString(dir.resolve("entities.json"));
        assertEquals(1, countOccurrences(json, "block_state"),
                "500 identical displays must put their NBT in the palette exactly once");
        assertEquals(500, countOccurrences(json, "\"display\":\"#0\""),
                "and every entity must reference that one palette entry");
    }

    @Test
    void aLargeSidecarIsCompressedAndStillReadsBack() throws Exception {
        Path dir = tempDir();
        HouseEntityStore store = new HouseEntityStore(dir);

        // Distinct NBT per row so the palette cannot do the work and compression is what is measured.
        List<EntitySnapshot> many = new ArrayList<>();
        for (int i = 0; i < 4000; i++) {
            many.add(display(i, DISPLAY_NBT.replace("stone", "stone_" + i)));
        }
        store.write(many);

        Path file = dir.resolve("entities.json");
        byte[] raw = Files.readAllBytes(file);
        assertEquals(0x1f, raw[0] & 0xff, "a sidecar past the threshold should be gzipped");
        assertTrue(raw.length * 4L < 4000L * DISPLAY_NBT.length(),
                "and should be much smaller than the text it holds, was " + raw.length);

        List<EntitySnapshot> read = new HouseEntityStore(dir).load();
        assertEquals(4000, read.size(), "compression must be transparent to the reader");
        assertTrue(read.getFirst().display().contains("stone_0"), "with its NBT intact");
    }

    private static int countOccurrences(String haystack, String needle) {
        int count = 0;
        for (int i = haystack.indexOf(needle); i >= 0; i = haystack.indexOf(needle, i + needle.length())) {
            count++;
        }
        return count;
    }

    @Test
    void anUnchangedSidecarIsNotWrittenAgain() throws Exception {
        Path dir = tempDir();
        HouseEntityStore store = new HouseEntityStore(dir);
        List<EntitySnapshot> entities = List.of(display(0, DISPLAY_NBT));

        store.write(entities);
        Path file = dir.resolve("entities.json");
        byte[] first = Files.readAllBytes(file);
        Files.setLastModifiedTime(file, java.nio.file.attribute.FileTime.fromMillis(0));

        store.write(entities);
        assertEquals(0L, Files.getLastModifiedTime(file).toMillis(),
                "an autosave that would write identical bytes must not touch the file");

        store.write(List.of(display(1, DISPLAY_NBT)));
        assertTrue(Files.getLastModifiedTime(file).toMillis() > 0L,
                "but a real change must still be written");
        assertTrue(Files.readAllBytes(file).length > 0 && !java.util.Arrays.equals(first, Files.readAllBytes(file)),
                "and the new content must actually differ");
    }

    @Test
    void savedDisplaysSurviveASaveWithNoLiveDisplays() {
        Path dir = tempDir();
        new HouseEntityStore(dir).write(List.of(display(0, DISPLAY_NBT), display(1, DISPLAY_NBT)));

        HouseEntityStore store = new HouseEntityStore(dir);
        store.load();
        assertTrue(store.save(List.of()), "the save must succeed");

        List<EntitySnapshot> read = new HouseEntityStore(dir).load();
        assertEquals(2, read.size(), "saved displays must be written back, not dropped");
        assertEquals(DISPLAY_NBT, read.getFirst().display());
    }

    @Test
    void theOldBareArrayShapeStillLoads() throws Exception {
        Path dir = tempDir();
        // v1: a bare array with no palette and no version, the shape every existing plot is in.
        Files.writeString(dir.resolve("entities.json"),
                "[{\"type\":\"minecraft:cow\",\"x\":1.0,\"y\":64.0,\"z\":2.0,"
                        + "\"yaw\":0.0,\"pitch\":0.0,\"health\":10.0}]");

        List<EntitySnapshot> read = new HouseEntityStore(dir).load();
        assertEquals(1, read.size(), "an existing plot must not lose its entities to the format bump");
        assertEquals("minecraft:cow", read.getFirst().type());
        assertNull(read.getFirst().display(), "and a v1 row has no display to resolve");
    }

    /** The Invisible toggle is gone: a stale {@code "invisible": true} must be ignored, not fail the whole sidecar. */
    @Test
    void anNpcSavedInvisibleLoadsWithTheDeadFlagIgnored() throws Exception {
        Path dir = tempDir();
        Files.writeString(dir.resolve("entities.json"),
                "[{\"type\":\"minecraft:villager\",\"x\":1.0,\"y\":64.0,\"z\":2.0,"
                        + "\"yaw\":0.0,\"pitch\":0.0,\"health\":20.0,"
                        + "\"npc\":{\"lookAtPlayer\":true,\"glow\":false,\"invisible\":true,"
                        + "\"silent\":false,\"baby\":false,\"villagerTypeIndex\":0,\"id\":\"engine-1\"}}]");

        List<EntitySnapshot> read = new HouseEntityStore(dir).load();
        assertEquals(1, read.size(), "a stale field must not cost the plot its entities");
        EntitySnapshot.NpcData npc = read.getFirst().npc();
        assertEquals("engine-1", npc.id(), "and the rest of the NPC must survive the dropped flag");
        assertTrue(npc.lookAtPlayer(), "including the toggles that are still real");
    }

    /** A hologram's NPC link is an engine id on its row and must survive the sidecar like the lines do. */
    @Test
    void aLinkedHologramKeepsItsNpcAcrossASave() {
        Path dir = tempDir();
        EntitySnapshot linked = new EntitySnapshot("minecraft:armor_stand", 1.0, 64.0, 2.0, 0f, 0f, 0f,
                null, List.of("&aShop Keeper"), null, null, null, "engine-1");
        new HouseEntityStore(dir).write(List.of(linked));

        List<EntitySnapshot> read = new HouseEntityStore(dir).load();
        assertEquals(1, read.size());
        assertEquals("engine-1", read.getFirst().hologramLink(), "the link must come back with the row");
        assertEquals(List.of("&aShop Keeper"), read.getFirst().hologram(), "and so must its lines");
    }

    /**
     * Plots saved before linking keep NPC labels in {@code npc.hologramLines}; it must stay readable because House
     * turns it into a linked hologram on load.
     */
    @Test
    void anOldNpcOwnedHologramIsStillReadableToMigrate() throws Exception {
        Path dir = tempDir();
        Files.writeString(dir.resolve("entities.json"),
                "[{\"type\":\"minecraft:villager\",\"x\":1.0,\"y\":64.0,\"z\":2.0,"
                        + "\"yaw\":0.0,\"pitch\":0.0,\"health\":20.0,"
                        + "\"npc\":{\"lookAtPlayer\":true,\"glow\":false,\"silent\":false,"
                        + "\"baby\":false,\"villagerTypeIndex\":0,\"id\":\"engine-7\","
                        + "\"hologramLines\":[\"&aShop Keeper\",\"&7Open\"]}}]");

        List<EntitySnapshot> read = new HouseEntityStore(dir).load();
        assertEquals(1, read.size());
        EntitySnapshot.NpcData npc = read.getFirst().npc();
        assertEquals(List.of("&aShop Keeper", "&7Open"), npc.hologramLines(),
                "the legacy lines must survive the read, or the migration has nothing to move");
        assertEquals("engine-7", npc.id(), "and the id the new hologram links itself to");
    }

    @TempDir
    Path temp;

    private Path tempDir() {
        return temp;
    }
}
