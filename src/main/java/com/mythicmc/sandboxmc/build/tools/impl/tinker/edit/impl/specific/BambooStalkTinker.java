package com.mythicmc.sandboxmc.build.tools.impl.tinker.edit.impl.specific;

import com.mythicmc.sandboxmc.build.blocks.handlers.BambooStalkBlock;
import com.mythicmc.sandboxmc.build.blocks.properties.enums.BambooLeaves;
import com.mythicmc.sandboxmc.build.tools.impl.tinker.edit.TinkerEditHandler;
import com.mythicmc.sandboxmc.build.tools.impl.tinker.edit.impl.generic.CycleEnumTinker;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.instance.block.Block;

public class BambooStalkTinker implements TinkerEditHandler {
    private final AgeTinker ageTinker = new AgeTinker();
    private final CycleEnumTinker<BambooLeaves> leavesTinker = new CycleEnumTinker<>(BambooStalkBlock.LEAVES);

    @Override
    public Block edit(BlockVec blockPos, Vec cursorPos, Vec raycastEntry, Block block) {
        if (cursorPos.y() == 1) {
            return ageTinker.edit(blockPos, cursorPos, raycastEntry, block);
        }
        return leavesTinker.edit(blockPos, cursorPos, raycastEntry, block);
    }
}
