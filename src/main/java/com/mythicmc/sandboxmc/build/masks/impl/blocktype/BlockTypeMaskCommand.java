package com.mythicmc.sandboxmc.build.masks.impl.blocktype;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.masks.api.MaskItemCommand;
import com.mythicmc.sandboxmc.build.commands.masks.api.MaskItemExecutor;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.minecraft.ArgumentBlockState;
import net.minestom.server.instance.block.Block;

public class BlockTypeMaskCommand extends MaskItemCommand<BlockTypeMask> {
    public BlockTypeMaskCommand(BlockTypeMask mask) {
        super(mask);

        ArgumentBlockState blockArg = ArgumentType.BlockState("block to match");
        addSyntax(new MaskItemExecutor<>(mask) {
            @Override
            public void modifyData(BuildPlayer player, BlockTypeMask.Data data, CommandContext context) {
                Block block = context.get(blockArg);
                data.setBlock(block);
            }
        }, blockArg);
    }
}
