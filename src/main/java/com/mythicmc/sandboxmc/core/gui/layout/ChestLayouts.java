package com.mythicmc.sandboxmc.core.gui.layout;

public final class ChestLayouts {
    public static final ChestLayout INSIDE = new ChestLayout(
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    );

    private ChestLayouts() {
    }

    public static ChestLayout centeredSecondRowSpaced(int amount) {
        return switch (amount) {
            case 1 -> new ChestLayout(13);
            case 2 -> new ChestLayout(12, 14);
            case 3 -> new ChestLayout(11, 13, 15);
            case 4 -> new ChestLayout(10, 12, 14, 16);
            case 5 -> new ChestLayout(11, 12, 13, 14, 15);
            case 6 -> new ChestLayout(10, 11, 12, 14, 15, 16);
            default -> new ChestLayout(10, 11, 12, 13, 14, 15, 16);
        };
    }
}
