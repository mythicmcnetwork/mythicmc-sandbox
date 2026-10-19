package com.mythicmc.sandboxmc.backup;

/**
 * Stored in the manifest and shown in listings. The id is the on-disk form and appears in manifest
 * filenames: changing one orphans existing snapshots.
 */
public enum BackupReason {
    AUTOSAVE("autosave"),
    EMPTIED("emptied"),
    PLOT_RESIZE("plot-resize"),
    BULK_EDIT("bulk-edit"),
    PRE_RESTORE("pre-restore"),
    SHUTDOWN("shutdown"),
    DAILY("daily"),
    MANUAL("manual"),
    ANVIL_ARCHIVE("anvil-archive");

    private final String id;

    BackupReason(String id) {
        this.id = id;
    }

    /** Do not change one without migrating existing manifests. */
    public String id() {
        return id;
    }

    public static BackupReason byId(String id) {
        for (BackupReason reason : values()) {
            if (reason.id.equals(id)) {
                return reason;
            }
        }
        return null;
    }
}
