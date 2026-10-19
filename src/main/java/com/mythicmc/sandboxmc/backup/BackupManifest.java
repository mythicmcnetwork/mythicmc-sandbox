package com.mythicmc.sandboxmc.backup;

import java.util.Map;
import java.util.UUID;

/**
 * The manifest is the backup: plot-relative path to SHA-256 per file, over the shared ObjectStore.
 * Path-based so a format change just makes it shorter. createdAt is epoch millis stamped by the
 * caller, never the tick clock.
 */
public record BackupManifest(int version,
                             UUID owner,
                             int slot,
                             BackupReason reason,
                             long createdAt,
                             Map<String, String> files,
                             long totalBytes) {

    /** Bump on any breaking change to the fields. */
    public static final int VERSION = 1;

    public BackupManifest {
        files = Map.copyOf(files);
    }

    public String id() {
        return createdAt + "-" + reason.id();
    }
}
