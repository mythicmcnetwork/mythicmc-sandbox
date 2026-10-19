package com.mythicmc.sandboxmc.core.gui.layout;

import java.util.List;

public final class ChestLayout {
    private final int[] slots;

    public ChestLayout(int... slots) {
        this.slots = slots;
    }

    public <T> void distribute(List<T> list, LayoutDistributor<T> distributor) {
        int amount = Math.min(list.size(), slots.length);
        for (int i = 0; i < amount; i++) {
            distributor.consume(slots[i], list.get(i));
        }
    }

    public int size() {
        return slots.length;
    }

    public interface LayoutDistributor<T> {
        void consume(int slot, T item);
    }
}
