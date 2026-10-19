package com.mythicmc.sandboxmc.build.tools.impl.tinker.edit.impl.generic;

import com.mythicmc.sandboxmc.build.blocks.properties.BooleanProp;
import com.mythicmc.sandboxmc.build.tools.impl.tinker.edit.TinkerEditHandler;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.instance.block.Block;

public class ToggleBooleanTinker implements TinkerEditHandler {
    private final BooleanProp property;

    public ToggleBooleanTinker(BooleanProp property) {
        this.property = property;
    }

    @Override
    public Block edit(BlockVec blockPos, Vec cursorPos, Vec raycastEntry, Block block) {
        return property.invertedOn(block);
    }
}
