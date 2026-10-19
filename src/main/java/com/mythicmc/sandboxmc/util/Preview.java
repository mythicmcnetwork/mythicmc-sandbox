package com.mythicmc.sandboxmc.util;

import com.mythicmc.sandboxmc.core.config.Env;

/** Gate for work not yet shipped to players. Off unless {@code SANDBOX_PREVIEW=true}; read once at boot. */
public final class Preview {

    private static final boolean ENABLED = Env.getBool("SANDBOX_PREVIEW", false);

    private Preview() {
    }

    public static boolean enabled() {
        return ENABLED;
    }
}
