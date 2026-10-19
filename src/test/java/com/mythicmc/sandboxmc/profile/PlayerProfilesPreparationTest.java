package com.mythicmc.sandboxmc.profile;

import com.google.gson.Gson;
import com.mythicmc.sandboxmc.support.ScopeTestPlayer;
import net.kyori.adventure.nbt.TagStringIO;
import net.kyori.adventure.text.Component;
import net.minestom.server.MinecraftServer;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.player.AsyncPlayerConfigurationEvent;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.event.player.PlayerSpawnEvent;
import net.minestom.server.instance.InstanceContainer;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.item.component.BlockPredicates;
import net.minestom.server.network.player.GameProfile;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;

class PlayerProfilesPreparationTest {
    @TempDir Path directory;
    InstanceContainer world;
    ScopeTestPlayer player;
    GlobalEventHandler events;

    @BeforeAll static void init() {
        try { MinecraftServer.init(); } catch (IllegalStateException alreadyInitialized) { }
    }

    @BeforeEach void fixture() {
        world = MinecraftServer.getInstanceManager().createInstanceContainer();
        player = new ScopeTestPlayer(world);
        events = new GlobalEventHandler();
        new PlayerProfiles(directory).register(events);
    }

    @AfterEach void releaseWorld() { MinecraftServer.getInstanceManager().unregisterInstance(world); }

    @Test void asyncPreparationDoesNotMutatePlayerAndSpawnRetainsComponentsAndSanitizerRules() throws Exception {
        ItemStack legal = ItemStack.of(Material.DIAMOND_PICKAXE).withCustomName(Component.text("Saved tool"))
                .with(DataComponents.LORE, List.of(Component.text("kept lore"))).with(DataComponents.DAMAGE, 7);
        ItemStack dirty = ItemStack.of(Material.STONE).with(DataComponents.CAN_BREAK, BlockPredicates.NEVER);
        write(player, "CREATIVE", Map.of("0", snbt(legal), "1", snbt(dirty),
                "2", snbt(ItemStack.of(Material.COMMAND_BLOCK)), "45", snbt(ItemStack.of(Material.SHIELD))));
        player.getInventory().setItemStack(42, ItemStack.of(Material.APPLE));
        player.setGameMode(GameMode.SURVIVAL);
        prepare(player);
        assertEquals(GameMode.SURVIVAL, player.getGameMode());
        assertEquals(Material.APPLE, player.getInventory().getItemStack(42).material());
        spawn(player, true);
        assertEquals(GameMode.CREATIVE, player.getGameMode());
        assertEquals(legal, player.getInventory().getItemStack(0));
        assertEquals(Material.STONE, player.getInventory().getItemStack(1).material());
        assertNull(player.getInventory().getItemStack(1).get(DataComponents.CAN_BREAK));
        assertTrue(player.getInventory().getItemStack(2).isAir());
        assertTrue(player.getInventory().getItemStack(42).isAir());
        assertEquals(Material.SHIELD, player.getInventory().getItemStack(45).material());
        player.getInventory().setItemStack(0, ItemStack.of(Material.DIRT));
        spawn(player, true);
        assertEquals(Material.DIRT, player.getInventory().getItemStack(0).material(), "application is once per load");
    }

    @Test void unknownGamemodeAndUnreadableItemsKeepLegacyFallbackAndSlotBounds() throws Exception {
        player.setGameMode(GameMode.ADVENTURE);
        write(player, "NOT_A_MODE", Map.of("0", "unreadable SNBT", "bad-slot", "unreadable SNBT",
                "-1", "unreadable SNBT", "46", "unreadable SNBT", "3", snbt(ItemStack.of(Material.DIAMOND))));
        prepare(player);
        spawn(player, true);
        assertEquals(GameMode.ADVENTURE, player.getGameMode());
        assertTrue(player.getInventory().getItemStack(0).isAir());
        assertEquals(Material.DIAMOND, player.getInventory().getItemStack(3).material());
    }

    @Test void missingProfileAndSameEntityReconfigurationDoNotClearLiveInventory() throws Exception {
        player.getInventory().setItemStack(0, ItemStack.of(Material.APPLE));
        prepare(player);
        spawn(player, true);
        assertEquals(Material.APPLE, player.getInventory().getItemStack(0).material());
        write(player, null, Map.of("0", snbt(ItemStack.of(Material.DIAMOND))));
        prepare(player);
        spawn(player, false);
        assertEquals(Material.APPLE, player.getInventory().getItemStack(0).material());
        spawn(player, true);
        assertEquals(Material.APPLE, player.getInventory().getItemStack(0).material(),
                "same-entity configuration must not stage an external profile over live inventory");
    }

    @Test void disconnectedOldEntityCannotConsumeOrDiscardReplacementProfile() throws Exception {
        write(player, "CREATIVE", Map.of("0", snbt(ItemStack.of(Material.DIAMOND))));
        var replacement = new Player(new ScopeTestPlayer(world).getPlayerConnection(),
                new GameProfile(player.getUuid(), "Replacement"));
        prepare(replacement);
        player.getPlayerConnection().disconnect();
        events.call(new PlayerDisconnectEvent(player));
        spawn(player, true);
        assertTrue(player.getInventory().getItemStack(0).isAir());
        spawn(replacement, true);
        assertEquals(Material.DIAMOND, replacement.getInventory().getItemStack(0).material());
        assertEquals(GameMode.CREATIVE, replacement.getGameMode());
    }

    @Test void configurationThatStartsAfterDisconnectCannotStageAProfile() throws Exception {
        write(player, "CREATIVE", Map.of("0", snbt(ItemStack.of(Material.DIAMOND))));
        player.getInventory().setItemStack(0, ItemStack.of(Material.APPLE));
        player.getPlayerConnection().disconnect();
        assertFalse(player.isOnline());
        prepare(player);
        spawn(player, true);
        assertEquals(Material.APPLE, player.getInventory().getItemStack(0).material());
    }

    @Test void unreadableItemIsSkippedAtApplicationAfterClearNotDuringPreparation() throws Exception {
        write(player, "CREATIVE", Map.of("0", "unreadable SNBT"));
        player.getInventory().setItemStack(42, ItemStack.of(Material.APPLE));
        prepare(player);
        assertEquals(Material.APPLE, player.getInventory().getItemStack(42).material());
        spawn(player, true);
        assertEquals(GameMode.CREATIVE, player.getGameMode());
        assertTrue(player.getInventory().getItemStack(0).isAir());
        assertTrue(player.getInventory().getItemStack(42).isAir());
    }

    private void prepare(Player target) throws Exception {
        CompletableFuture.runAsync(() -> events.call(new AsyncPlayerConfigurationEvent(target, true)),
                Thread::startVirtualThread).get(5, java.util.concurrent.TimeUnit.SECONDS);
    }
    private void spawn(Player target, boolean first) { events.call(new PlayerSpawnEvent(target, world, first)); }
    private static String snbt(ItemStack item) throws Exception { return TagStringIO.tagStringIO().asString(item.toItemNBT()); }
    private void write(Player target, String mode, Map<String, String> items) throws Exception {
        Map<String, Object> document = new LinkedHashMap<>();
        document.put("gameMode", mode); document.put("items", items);
        Files.writeString(directory.resolve(target.getUuid() + ".json"), new Gson().toJson(document));
    }
}
