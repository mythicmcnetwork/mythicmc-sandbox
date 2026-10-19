package com.mythicmc.sandboxmc.build.tools.impl.tinker.edit.impl.specific;

import com.mythicmc.sandboxmc.core.gui.listing.cycle.Cycle;
import com.mythicmc.sandboxmc.build.blocks.handlers.WallBlock;
import com.mythicmc.sandboxmc.build.blocks.properties.EnumProp;
import com.mythicmc.sandboxmc.build.blocks.properties.enums.WallHeight;
import com.mythicmc.sandboxmc.build.support.DirectionUtils;
import com.mythicmc.sandboxmc.build.tools.impl.tinker.edit.TinkerEditHandler;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.instance.block.Block;
import net.minestom.server.utils.Direction;

public class WallTinker implements TinkerEditHandler {
    @Override
    public Block edit(BlockVec blockPos, Vec cursorPos, Vec raycastEntry, Block block) {
        Direction direction = DirectionUtils.closestXZ(cursorPos.sub(0.5));

        EnumProp<WallHeight> property = WallBlock.getDirectional(direction);

        WallHeight wallHeight = property.get(block);
        Cycle<WallHeight> cycle = Cycle.fromEnum(WallHeight.values(), wallHeight);
        wallHeight = cycle.goForward();

        return property.get(wallHeight).on(block);
    }
}
