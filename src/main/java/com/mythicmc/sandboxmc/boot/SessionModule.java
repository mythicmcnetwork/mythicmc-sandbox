package com.mythicmc.sandboxmc.boot;

import com.mythicmc.sandboxmc.cinematic.CinematicPlayback;
import com.mythicmc.sandboxmc.build.storage.enderchest.EnderChestStorage;
import com.mythicmc.sandboxmc.build.storage.playerdata.gradients.GradientLibrary;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.storage.HouseChunkStreaming;
import net.minestom.server.event.player.PlayerMoveEvent;
import com.mythicmc.sandboxmc.mail.Mailbox;
import com.mythicmc.sandboxmc.build.storage.playerdata.BuildModeStore;
import com.mythicmc.sandboxmc.profile.PlayerProfiles;
import com.mythicmc.sandboxmc.security.CreativeItemGuard;
import com.mythicmc.sandboxmc.plot.PlotBoundary;
import com.mythicmc.sandboxmc.recipe.Workstations;
import com.mythicmc.sandboxmc.plot.PlotInventories;
import com.mythicmc.sandboxmc.plot.Plots;
import com.mythicmc.sandboxmc.session.VisitorTest;
import com.mythicmc.sandboxmc.session.Welcome;
import com.mythicmc.sandboxmc.session.WelcomeStore;
import com.mythicmc.sandboxmc.util.SandboxPaths;
import com.mythicmc.sandboxmc.worldgen.WorldEntry;
import com.mythicmc.sandboxmc.worldgen.gen.BiomeRegistrySync;
import net.minestom.server.entity.Player;
import net.minestom.server.event.player.AsyncPlayerConfigurationEvent;
import net.minestom.server.event.player.PlayerSpawnEvent;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.tag.Tag;

/**
 * Order is load-bearing: anything that restores a player's real gamemode or inventory registers BEFORE
 * PlayerProfiles, so the save reads real state.
 */
final class SessionModule {

    private static final Tag<Pos> LOGIN_RESPAWN = Tag.Transient("sandbox_login_respawn");

    private SessionModule() {
    }

    static void install(BootContext ctx) {
        ctx.events.addListener(PlayerMoveEvent.class, event -> {
            if (event.isCancelled()) return;
            var player = event.getPlayer();
            var from = player.getPosition();
            var to = event.getNewPosition();
            if (from.chunkX() == to.chunkX() && from.chunkZ() == to.chunkZ()) return;
            int dx = Integer.compare(to.chunkX(), from.chunkX());
            int dz = Integer.compare(to.chunkZ(), from.chunkZ());
            HouseChunkStreaming.hint(player.getInstance(), to.add(dx * 32, 0, dz * 32),
                    player.effectiveViewDistance() + 2);
        });
        // Restore temporary camera state before boundary stashes and profiles capture the player.
        CinematicPlayback.register(ctx.events);
        // After the cinematic restore, so a player who quits mid-cinematic is recorded where they really stood.
        ctx.events.addListener(PlayerDisconnectEvent.class, event -> {
            House leaving = ctx.houses.byInstance(event.getPlayer().getInstance());
            if (leaving != null) {
                leaving.recordLeaving(event.getPlayer());
            }
        });
        // Login spawns at the respawn point, aimed at where they last left; dying must still return them to spawn.
        ctx.events.addListener(PlayerSpawnEvent.class, event -> {
            Pos respawn = event.getPlayer().getTag(LOGIN_RESPAWN);
            if (respawn != null) {
                event.getPlayer().removeTag(LOGIN_RESPAWN);
                event.getPlayer().setRespawnPoint(respawn);
            }
        });
        ctx.events.addListener(AsyncPlayerConfigurationEvent.class, event -> {
            Player player = event.getPlayer();
            if (ctx.betaAllowlist.rejectIfNotAllowed(player)) {
                return;
            }
            // A reconfigure from WorldEntry spawns into that shared world. Ignored on a first
            // login so a stale entry can't hijack the spawn.
            net.minestom.server.instance.Instance worldTarget = WorldEntry.take(player.getUuid());
            if (worldTarget != null && !event.isFirstConfig()) {
                // A reconfigure defaults sendRegistryData to false; force it on so the client re-
                // receives biome/dimension registries.
                event.setSendRegistryData(true);
                HouseChunkStreaming.prepareLogin(worldTarget, player.getRespawnPoint(), player.effectiveViewDistance());
                if (!player.isOnline()) return;
                event.setSpawningInstance(worldTarget);
                // Snapshot last, after the target instance is resolved, so biomes its house
                // registered are counted.
                BiomeRegistrySync.snapshot(player);
                return;
            }
            House home;
            try {
                home = ctx.houses.getOrCreate(player.getUuid(), ctx.lastHouses.slotFor(player.getUuid()),
                        player::isOnline);
            } catch (java.util.concurrent.CancellationException cancelled) {
                if (player.isOnline()) player.kick(net.kyori.adventure.text.Component.text(
                        "Sandbox loading was interrupted. Please reconnect shortly."));
                return;
            }
            Pos arrival = home.arrival(player, home.worldSpawn());
            HouseChunkStreaming.prepareLogin(home.instance(), arrival, player.effectiveViewDistance());
            if (!player.isOnline()) return;
            event.setSpawningInstance(home.instance());
            player.setRespawnPoint(arrival);
            if (!arrival.samePoint(home.worldSpawn())) {
                player.setTag(LOGIN_RESPAWN, home.worldSpawn());
            }
            // Snapshot after getOrCreate (loading the house registers its biomes) so a first login
            // is not stale.
            BiomeRegistrySync.snapshot(player);
        });
        // isFirstSpawn is only first-per-session, so a persistent store gates the one-time intro.
        WelcomeStore welcomed = new WelcomeStore(SandboxPaths.data("players", "welcomed.json"));
        ctx.welcome = welcomed;
        ctx.events.addListener(PlayerSpawnEvent.class, event -> {
            if (event.isFirstSpawn() && welcomed.firstTime(event.getPlayer().getUuid())) {
                Welcome.sendFirstTime(event.getPlayer());
            }
        });

        // Before PlayerProfiles so its disconnect restores the build gamemode before the profile save.
        VisitorTest.register(ctx.events);

        // The plot boundary owns crossing between sandboxes. Order: before GameRuleService (real
        // gamemode captured before guest mode overwrites it), before SandboxHotbar (pinned star re-
        // given after the swap), before PlayerProfiles (disconnect banks real state first).
        Plots.install(ctx.houses);
        if (ctx.plotInventories == null) {
            ctx.plotInventories = new PlotInventories(SandboxPaths.data("players", "plot-inventories"));
        }
        // Before PlotBoundary: a disconnect returns a crafting table's inputs before the inventory is banked.
        Workstations.register(ctx.events, ctx.houses);
        PlotBoundary.register(ctx.events, ctx.plotInventories);

        // Minecraft's saved-hotbar feature otherwise imports arbitrary items from other worlds.
        CreativeItemGuard.register(ctx.events);

        if (ctx.profiles == null) {
            ctx.profiles = new PlayerProfiles(SandboxPaths.data("players", "profiles"));
        }
        ctx.profiles.register(ctx.events);

        BuildModeStore.init(SandboxPaths.data("players", "buildmode.json"));

        EnderChestStorage.init(SandboxPaths.data("players", "enderchests.json"));

        GradientLibrary.init(SandboxPaths.data("players", "gradients.json"));

        ctx.skins = ctx.server.skins();

        ctx.mail = new Mailbox(SandboxPaths.data("players", "mail.json"));
        ctx.mail.register(ctx.events);
    }
}
