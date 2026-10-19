package com.mythicmc.sandboxmc.build.jobs;

import com.mythicmc.sandboxmc.build.history.Change;
import net.minestom.server.collision.BoundingBox;

import java.util.function.BooleanSupplier;

public interface BlocksWork {
    boolean work(BooleanSupplier greenFlag);

    int getPlacedSoFar();

    int getTotalToPlace();

    BoundingBox getBoundingBox();

    default boolean hadOutOfBounds() {
        return false;
    }

    Change getChange();
}
