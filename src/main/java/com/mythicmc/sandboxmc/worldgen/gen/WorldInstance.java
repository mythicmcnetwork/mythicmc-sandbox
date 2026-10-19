package com.mythicmc.sandboxmc.worldgen.gen;

import java.util.ArrayList;
import java.util.List;

/**
 * A world is just a generator id, seed, border and decoration refs; a reseed is a new seed. Player edits live in a
 * separate diffs file.
 */
public final class WorldInstance {

    public static final class DecorationRef {
        public String ownerUuid;
        public String decorationId;

        public DecorationRef() {
        }

        public DecorationRef(String ownerUuid, String decorationId) {
            this.ownerUuid = ownerUuid;
            this.decorationId = decorationId;
        }
    }

    public String id;
    public String name;
    /** The Divine+ player who created it; null for a network world made by staff in admin mode. */
    public String ownerUuid;
    public String generatorId = "default";
    public long seed;
    /** World border diameter in blocks (the bounded 25k cap), centred on the origin. */
    public int borderDiameter = 25_000;
    public long createdMillis;
    public List<DecorationRef> decorations = new ArrayList<>();

    public WorldInstance() {
    }
}
