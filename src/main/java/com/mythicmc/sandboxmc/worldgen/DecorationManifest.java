package com.mythicmc.sandboxmc.worldgen;

public final class DecorationManifest {

    public String id;
    public String name;
    public String authorUuid;
    public String authorName;
    public long createdMillis;

    /** Bounding box in cells; the largest dx/dz across a world's set bounds the chunk scan. */
    public int dx;
    public int dy;
    public int dz;

    public int ox;
    public int oy;
    public int oz;

    public Placement placement = new Placement();
}
