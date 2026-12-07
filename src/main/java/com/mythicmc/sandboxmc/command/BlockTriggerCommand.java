package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.blocktrigger.BlockTriggerWand;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;

public final class BlockTriggerCommand extends SandboxCommands.PlayerCommand {
    public BlockTriggerCommand() {
        super(Gates.of(Capability.BUILD), "command.block-trigger-command.only-player", player -> {
            player.getInventory().addItemStack(BlockTriggerWand.item());
            Sounds.success(player);
            Msg.success(player, Strings.text("command.block-trigger-command.success"));
        }, "blocktrigger", "btwand");
    }
}
