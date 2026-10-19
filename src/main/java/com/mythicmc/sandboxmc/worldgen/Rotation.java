package com.mythicmc.sandboxmc.worldgen;

import net.minestom.server.instance.block.Block;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The cell mapping is exact; the state mapping is best-effort for facing, axis and rotation and leaves other
 * properties untouched.
 */
public enum Rotation {

    NONE(0),
    CW90(1),
    CW180(2),
    CW270(3);

    private static final List<String> CARDINALS = List.of("north", "east", "south", "west");

    private final int quarters;

    Rotation(int quarters) {
        this.quarters = quarters;
    }

    public static Rotation fromDegrees(int degrees) {
        return switch (((degrees % 360) + 360) % 360) {
            case 90 -> CW90;
            case 180 -> CW180;
            case 270 -> CW270;
            default -> NONE;
        };
    }

    public int rotatedDx(int dx, int dz) {
        return quarters % 2 == 0 ? dx : dz;
    }

    public int rotatedDz(int dx, int dz) {
        return quarters % 2 == 0 ? dz : dx;
    }

    /** mirror flips across x first, matching the state remap. The vertical coordinate never changes. */
    public int[] map(int i, int k, int dx, int dz, boolean mirror) {
        if (mirror) {
            i = dx - 1 - i;
        }
        return switch (quarters) {
            case 1 -> new int[]{dz - 1 - k, i};
            case 2 -> new int[]{dx - 1 - i, dz - 1 - k};
            case 3 -> new int[]{k, dx - 1 - i};
            default -> new int[]{i, k};
        };
    }

    public int[] invMap(int ri, int rk, int dx, int dz, boolean mirror) {
        int i;
        int k;
        switch (quarters) {
            case 1 -> { i = rk; k = dz - 1 - ri; }
            case 2 -> { i = dx - 1 - ri; k = dz - 1 - rk; }
            case 3 -> { i = dx - 1 - rk; k = ri; }
            default -> { i = ri; k = rk; }
        }
        if (mirror) {
            i = dx - 1 - i;
        }
        return new int[]{i, k};
    }

    public double[] mapPoint(double x, double z, int dx, int dz, boolean mirror) {
        if (mirror) {
            x = dx - x;
        }
        return switch (quarters) {
            case 1 -> new double[]{dz - z, x};
            case 2 -> new double[]{dx - x, dz - z};
            case 3 -> new double[]{z, dx - x};
            default -> new double[]{x, z};
        };
    }

    public float rotateYaw(float yaw, boolean mirror) {
        float y = mirror ? -yaw : yaw;
        return y + quarters * 90f;
    }

    public Block rotate(Block block, boolean mirror) {
        Map<String, String> props = block.properties();
        if (props.isEmpty() || (quarters == 0 && !mirror)) {
            return block;
        }
        Map<String, String> out = new HashMap<>(props);
        boolean changed = false;

        String facing = props.get("facing");
        if (facing != null) {
            String rotated = rotateCardinal(facing, mirror);
            if (!rotated.equals(facing)) {
                out.put("facing", rotated);
                changed = true;
            }
        }

        String axis = props.get("axis");
        if (axis != null && quarters % 2 == 1) {
            if (axis.equals("x")) {
                out.put("axis", "z");
                changed = true;
            } else if (axis.equals("z")) {
                out.put("axis", "x");
                changed = true;
            }
        }

        String rotation = props.get("rotation");
        if (rotation != null) {
            try {
                int r = Integer.parseInt(rotation);
                int mirrored = mirror ? (16 - r) & 15 : r;
                int rotated = (mirrored + quarters * 4) & 15;
                if (rotated != r) {
                    out.put("rotation", String.valueOf(rotated));
                    changed = true;
                }
            } catch (NumberFormatException ignored) {
                // a non-numeric rotation value is not the 16-step kind; leave it
            }
        }

        return changed ? block.withProperties(out) : block;
    }

    private String rotateCardinal(String facing, boolean mirror) {
        int index = CARDINALS.indexOf(facing);
        if (index < 0) {
            return facing;
        }
        if (mirror) {
            index = (4 - index) % 4;
        }
        return CARDINALS.get((index + quarters) % 4);
    }
}
