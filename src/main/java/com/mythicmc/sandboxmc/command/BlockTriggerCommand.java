package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.blocktrigger.BlockTriggerWand;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

public final class BlockTriggerCommand extends Command implements Gated {

    public BlockTriggerCommand() {
        super("blocktrigger", "btwand");

        setDefaultExecutor((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.fail(sender, Strings.text("command.block-trigger-command.only-player"));
                return;
            }
            if (!Access.can(player, Capability.BUILD)) {
                Msg.fail(player, Strings.text("command.block-trigger-command.no-access"));
                Sounds.fail(player);
                return;
            }
            player.getInventory().addItemStack(BlockTriggerWand.item());
            Sounds.success(player);
            Msg.success(player, Strings.text("command.block-trigger-command.success"));
        });
    }

    @Override
    public MenuGate gate() {
        return Gates.of(Capability.BUILD);
    }
}
