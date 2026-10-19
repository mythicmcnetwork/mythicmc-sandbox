package com.mythicmc.sandboxmc.audit;

import com.mythicmc.sandboxmc.core.config.Env;

/** The audit log is memory-only: each loaded sandbox keeps a bounded tail, lost on restart. */
public final class Audit {

    private Audit() {
    }

    public static void start() {
        AuditLog.install(Env.getInt("AUDIT_MEMORY_PER_HOUSE", 10_000));
    }

    public static void shutdown() {
        AuditLog.shutdown();
    }
}
