package com.mythicmc.sandboxmc.build.tools.impl.tinker.edit.impl.specific;

import com.mythicmc.sandboxmc.build.blocks.handlers.PipeBlock;
import com.mythicmc.sandboxmc.build.blocks.properties.BooleanProp;
import com.mythicmc.sandboxmc.build.support.DirectionUtils;
import com.mythicmc.sandboxmc.build.tools.impl.tinker.edit.TinkerEditHandler;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.instance.block.Block;
import net.minestom.server.utils.Direction;

public class ChorusPlantTinker implements TinkerEditHandler {
    @Override
    public Block edit(BlockVec blockPos, Vec cursorPos, Vec raycastEntry, Block block) {
        Direction direction = DirectionUtils.closestXYZ(cursorPos.sub(0.5));

        BooleanProp property = PipeBlock.getProperty(direction);

        return property.invertedOn(block);
    }
}
