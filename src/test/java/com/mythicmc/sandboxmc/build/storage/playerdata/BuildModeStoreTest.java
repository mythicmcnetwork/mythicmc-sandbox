package com.mythicmc.sandboxmc.build.storage.playerdata;

import net.kyori.adventure.nbt.TagStringIO;
import net.minestom.server.MinecraftServer;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.tag.Tag;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** Build Mode and hotbar setup must survive a restart: covers what shutdown writes and what boot reads back. */
class BuildModeStoreTest {

    private static final Tag<String> TOOL_TYPE = Tag.String("sandbox_build:tool_type");

    @BeforeAll
    static void init() {
        try {
            MinecraftServer.init(); // ItemStack needs the material registry
        } catch (IllegalStateException ignored) {
        }
    }

    @Test
    void aShutdownWritesTheModeAndTheConfiguredTools(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("buildmode.json");
        BuildModeStore.init(file);
        UUID player = UUID.randomUUID();

        BuildModeStore.setActive(player, true);
        BuildModeStore.setHotbar(player, new ItemStack[]{
                ItemStack.of(Material.POINTED_DRIPSTONE).withTag(TOOL_TYPE, "spike"),
                ItemStack.AIR
        });
        BuildModeStore.saveAll();

        com.google.gson.JsonObject entry = entryFor(file, player);
        assertTrue(entry.get("active").getAsBoolean(), "the fact that they were building is in the file");
        assertTrue(entry.getAsJsonObject("hotbar").get("0").getAsString().contains("spike"),
                "and so is the tool tag that says which tool slot 0 holds");

        // Leaving build mode is remembered, so the next login does not drag them back in.
        BuildModeStore.setActive(player, false);
        BuildModeStore.saveAll();
        assertFalse(entryFor(file, player).get("active").getAsBoolean(), "a deliberate exit is not resumed");
    }

    @Test
    void aBootReadsBackTheHotbarWithItsToolConfig(@TempDir Path dir) throws IOException {
        // A player this JVM has never seen, so the assertions can only pass by parsing the file.
        UUID player = UUID.randomUUID();
        ItemStack tool = ItemStack.of(Material.LEAD).withTag(TOOL_TYPE, "selection");
        Path file = dir.resolve("buildmode.json");
        Files.writeString(file, """
                {
                  "%s": {
                    "active": true,
                    "hotbar": { "1": %s }
                  }
                }
                """.formatted(player, gsonString(TagStringIO.tagStringIO().asString(tool.toItemNBT()))));

        BuildModeStore.init(file);

        assertTrue(BuildModeStore.wasActive(player), "they were building when the server went down");
        ItemStack[] hotbar = BuildModeStore.hotbar(player);
        assertNotNull(hotbar, "their hotbar came back");
        assertNull(hotbar[0], "an empty slot stays empty");
        assertEquals(Material.LEAD, hotbar[1].material(), "the tool is in the slot they left it in");
        assertEquals("selection", hotbar[1].getTag(TOOL_TYPE),
                "and it is still the tool it was, with the config that rides in its tags");

        assertFalse(BuildModeStore.wasActive(UUID.randomUUID()), "nobody else is dragged into Build Mode");
    }

    private static com.google.gson.JsonObject entryFor(Path file, UUID player) throws IOException {
        return com.google.gson.JsonParser.parseString(Files.readString(file))
                .getAsJsonObject().getAsJsonObject(player.toString());
    }

    private static String gsonString(String value) {
        return new com.google.gson.Gson().toJson(value);
    }
}
