package com.mythicmc.sandboxmc.core.gui.listing.filter;

import com.mythicmc.sandboxmc.core.gui.listing.cycle.CycleLabelable;

import java.util.function.Predicate;

public record MenuFilter<T>(
        String label,
        Predicate<T> predicate
) implements CycleLabelable {
}
