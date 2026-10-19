package com.mythicmc.sandboxmc.core.gui.listing.sort;

import com.mythicmc.sandboxmc.core.gui.listing.cycle.CycleLabelable;

import java.util.Comparator;

public record MenuSort<T>(
        String label,
        Comparator<T> sort
) implements CycleLabelable {
}
