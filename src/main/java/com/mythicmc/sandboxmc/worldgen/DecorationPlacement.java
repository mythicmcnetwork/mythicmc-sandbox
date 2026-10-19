package com.mythicmc.sandboxmc.worldgen;

public record DecorationPlacement(Decoration decoration, int x, int y, int z, Rotation rotation,
                                  boolean mirror) {

    public int sizeX() {
        return rotation.rotatedDx(decoration.manifest.dx, decoration.manifest.dz);
    }

    public int sizeZ() {
        return rotation.rotatedDz(decoration.manifest.dx, decoration.manifest.dz);
    }

    public int maxX() {
        return x + sizeX() - 1;
    }

    public int maxZ() {
        return z + sizeZ() - 1;
    }

    public boolean occupies(int wx, int wy, int wz) {
        int j = wy - y;
        int dy = decoration.manifest.dy;
        if (j < 0 || j >= dy) {
            return false;
        }
        int dx = decoration.manifest.dx;
        int dz = decoration.manifest.dz;
        int ri = wx - x;
        int rk = wz - z;
        if (ri < 0 || ri >= rotation.rotatedDx(dx, dz) || rk < 0 || rk >= rotation.rotatedDz(dx, dz)) {
            return false;
        }
        int[] src = rotation.invMap(ri, rk, dx, dz, mirror);
        int i = src[0];
        int k = src[1];
        if (i < 0 || i >= dx || k < 0 || k >= dz) {
            return false;
        }
        return !decoration.blocks.at(i, j, k).isAir();
    }

    public boolean overlapsChunk(int chunkX, int chunkZ) {
        int chunkMinX = chunkX << 4;
        int chunkMinZ = chunkZ << 4;
        int chunkMaxX = chunkMinX + 15;
        int chunkMaxZ = chunkMinZ + 15;
        return x <= chunkMaxX && maxX() >= chunkMinX && z <= chunkMaxZ && maxZ() >= chunkMinZ;
    }
}
