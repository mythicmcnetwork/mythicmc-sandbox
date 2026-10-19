package com.mythicmc.sandboxmc.build.selection;

import com.mythicmc.sandboxmc.build.support.SelectionCuboidStorage;

public sealed interface CuboidSelection permits NoCuboidSelection, OneCuboidSelection, TwoCuboidSelection {
    void tick();

    void remove();

    SelectionCuboidStorage toStorage();
}
