package com.mythicmc.sandboxmc.worldedit;

/**
 * The listable description of one blueprint (what a menu tile needs), one per blueprint in a player's index ({@code
 * data/players/blueprints/<owner>/index.json}). {@code authorUuid}/{@code authorName} are the original maker, kept for
 * attribution after an import. {@code shareCode} is null until published. Gson uses the component names as field names,
 * so keep them or existing index.json files break.
 */
public record BlueprintMeta(String id, String name, String authorUuid, String authorName,
                            long createdMillis, int dx, int dy, int dz, long blockCount,
                            String shareCode) {

    public long volume() {
        return (long) dx * dy * dz;
    }

    public BlueprintMeta withShareCode(String code) {
        return new BlueprintMeta(id, name, authorUuid, authorName, createdMillis, dx, dy, dz, blockCount, code);
    }

    public BlueprintMeta withName(String newName) {
        return new BlueprintMeta(id, newName, authorUuid, authorName, createdMillis, dx, dy, dz, blockCount, shareCode);
    }
}
