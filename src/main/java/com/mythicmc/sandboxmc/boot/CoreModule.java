package com.mythicmc.sandboxmc.boot;

import com.mythicmc.sandboxmc.core.text.CoreStrings;
import com.mythicmc.sandboxmc.audit.Audit;
import com.mythicmc.sandboxmc.backup.BackupHooks;
import com.mythicmc.sandboxmc.backup.BackupService;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.house.LastHouseStore;
import com.mythicmc.sandboxmc.perf.PerformanceMonitor;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.session.BetaAllowlist;
import com.mythicmc.sandboxmc.text.PlayerLanguage;
import com.mythicmc.sandboxmc.util.Preview;
import com.mythicmc.sandboxmc.util.SandboxPaths;
import net.minestom.server.MinecraftServer;

import java.nio.file.Path;

final class CoreModule {

    private static final Path HOUSES_ROOT = SandboxPaths.worlds("houses");
    /** Outside worlds/ so wiping the worlds never takes the backups. */
    private static final Path BACKUP_ROOT = SandboxPaths.backups();

    private CoreModule() {
    }

    static void install(BootContext ctx) {
        // create() not start(): the socket bind stays with Main.
        ctx.server = LocalServer.create();

        // Needs unspoofable usernames, so it refuses offline mode, asked of the mode core resolved.
        ctx.betaAllowlist = BetaAllowlist.fromEnv();
        if (ctx.betaAllowlist.enabled() && !ctx.server.authenticated()) {
            throw new IllegalStateException("SANDBOX_ALLOWLIST requires authenticated identities: "
                    + "set ONLINE_MODE=true or configure VELOCITY_SECRET.");
        }

        ctx.houses = new HouseManager(HOUSES_ROOT);
        // Snapshots hang off completed saves, off the tick. No delete path on purpose: retention runs
        // outside the server.
        ctx.backups = new BackupHooks(new BackupService(BACKUP_ROOT), ctx.houses, HOUSES_ROOT);
        // Access needs the house lookup; wire before any command or listener asks Access.can.
        Access.init(ctx.houses);
        ctx.lastHouses = new LastHouseStore(SandboxPaths.data("players", "last-house.json"));
        SandboxServices.setLastHouses(ctx.lastHouses);

        ctx.events = MinecraftServer.getGlobalEventHandler();
        // The client's locale picks the language. Preview only: the Spanish catalog is incomplete.
        if (Preview.enabled()) {
            CoreStrings.setLanguageResolver(PlayerLanguage::language);
        }
        PerformanceMonitor.init(ctx.events);
        // Started before anything that writes to it.
        Audit.start();
        ctx.betaAllowlist.logState();
    }
}
