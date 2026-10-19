package com.mythicmc.sandboxmc.build.tools.impl.tinker.edit.impl.generic;

import com.mythicmc.sandboxmc.core.gui.listing.cycle.Cycle;
import com.mythicmc.sandboxmc.build.blocks.properties.EnumProp;
import com.mythicmc.sandboxmc.build.tools.impl.tinker.edit.TinkerEditHandler;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.instance.block.Block;

import java.util.Arrays;
import java.util.List;

public class CycleEnumPartialTinker<T extends Enum<T>> implements TinkerEditHandler {
    private final EnumProp<T> prop;
    private final List<T> partials;

    public CycleEnumPartialTinker(EnumProp<T> prop, T... partials) {
        this.prop = prop;
        this.partials = Arrays.asList(partials);
    }


    @Override
    public Block edit(BlockVec blockPos, Vec cursorPos, Vec raycastEntry, Block block) {
        Cycle<T> cycle = new Cycle<>(partials);

        T value = prop.get(block);
        cycle.select(value);

        return prop.get(cycle.goForward()).on(block);
    }
}
