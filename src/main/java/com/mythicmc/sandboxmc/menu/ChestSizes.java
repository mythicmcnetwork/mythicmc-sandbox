package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.core.gui.ChestSize;

public final class ChestSizes {

    public static ChestSize ofRows(int rows) {
        int clamped = Math.max(1, Math.min(6, rows));
        return switch (clamped) {
            case 1 -> ChestSize.ONE;
            case 2 -> ChestSize.TWO;
            case 3 -> ChestSize.THREE;
            case 4 -> ChestSize.FOUR;
            case 5 -> ChestSize.FIVE;
            default -> ChestSize.SIX;
        };
    }

    private ChestSizes() {
    }
}
