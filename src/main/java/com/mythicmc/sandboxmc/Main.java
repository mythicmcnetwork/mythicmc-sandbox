package com.mythicmc.sandboxmc;

import com.mythicmc.sandboxmc.core.config.Env;
import com.mythicmc.sandboxmc.boot.BootFlags;
import com.mythicmc.sandboxmc.boot.Bootstrap;
import com.mythicmc.sandboxmc.boot.LocalServer;

public class Main {

    public static void main(String[] args) {
        // Must run first: these flags are read once, when the first Minestom class loads.
        BootFlags.applyAll();
        // NetworkAuth reads only -D and real env vars, so bridge .env.local (IDE runs) to it.
        for (String key : new String[] {"ENV", "ONLINE_MODE", "ALLOW_OFFLINE", "VELOCITY_SECRET"}) {
            String value = Env.get(key, null);
            if (value != null && System.getProperty(key) == null) System.setProperty(key, value);
        }

        LocalServer server = Bootstrap.wire();

        String host = Env.get("SERVER_HOST", "0.0.0.0");
        int port = Env.getInt("SERVER_PORT", 25565);
        server.server().start(host, port);
        org.slf4j.LoggerFactory.getLogger(Main.class).info("Sandbox by Vicente_1313, https://github.com/mythicmcnetwork/mythicmc-sandbox");
    }
}
