package com.mythicmc.sandboxmc.boot;

import com.mythicmc.sandboxmc.core.auth.NetworkAuth;
import com.mythicmc.sandboxmc.core.gui.Menus;
import com.mythicmc.sandboxmc.core.skin.Skins;
import com.mythicmc.sandboxmc.core.world.VanillaBiomes;
import net.minestom.server.MinecraftServer;

/** The Minestom server plus the shared services every module reads: auth mode and skins. */
public record LocalServer(MinecraftServer server, NetworkAuth.Mode mode, Skins skins) {

    public boolean authenticated() {
        return mode != NetworkAuth.Mode.OFFLINE;
    }

    /** Init Minestom without binding a socket; Main binds once every module is wired. */
    static LocalServer create() {
        NetworkAuth.Result auth = NetworkAuth.init();
        VanillaBiomes.install(MinecraftServer.process());
        // The F3 brand carries the credit the license requires.
        MinecraftServer.setBrandName("Sandbox by Vicente_1313");
        Menus.register();
        Skins skins = new Skins();
        skins.register(MinecraftServer.getGlobalEventHandler());
        MinecraftServer.getSchedulerManager().buildShutdownTask(skins::close);
        return new LocalServer(auth.server(), auth.mode(), skins);
    }
}
