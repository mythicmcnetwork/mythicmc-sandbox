package com.mythicmc.sandboxmc.build.tools.impl.tinker.edit.impl.specific;

import com.mythicmc.sandboxmc.build.blocks.handlers.PaneBlock;
import com.mythicmc.sandboxmc.build.blocks.properties.BooleanProp;
import com.mythicmc.sandboxmc.build.support.DirectionUtils;
import com.mythicmc.sandboxmc.build.tools.impl.tinker.edit.TinkerEditHandler;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.instance.block.Block;
import net.minestom.server.utils.Direction;

public class PaneTinker implements TinkerEditHandler {
    @Override
    public Block edit(BlockVec blockPos, Vec cursorPos, Vec raycastEntry, Block block) {
        Direction direction = DirectionUtils.closestXZ(cursorPos.sub(0.5));

        BooleanProp property = PaneBlock.fromDirection(direction);
        return property.invertedOn(block);
    }
}
