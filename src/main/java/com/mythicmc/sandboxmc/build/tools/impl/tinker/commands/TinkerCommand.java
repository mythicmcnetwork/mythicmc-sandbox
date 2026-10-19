package com.mythicmc.sandboxmc.build.tools.impl.tinker.commands;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.commands.tools.api.operation.CommandWithUsage;
import com.mythicmc.sandboxmc.build.commands.tools.api.operation.ToolOperationUsage;
import com.mythicmc.sandboxmc.build.tools.impl.tinker.TinkeredBlock;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.minecraft.ArgumentBlockState;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.ItemStack;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.List;

public class TinkerCommand extends Command implements CommandWithUsage {
    public static final String LABEL = "tinker";
    // No "item" alias: the sandbox owns /item.

    public TinkerCommand() {
        super(LABEL);

        ArgumentBlockState blockStateArg = ArgumentType.BlockState("block");
        addSyntax(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                Block block = context.get(blockStateArg);
                TinkeredBlock tinkered = new TinkeredBlock(block);
                ItemStack item = tinkered.toItem();
                player.getInventoryExtras().grab(item);

                player.msg().send(MsgCat.INVENTORY,
                        NamedTextColor.GREEN, Strings.text("build.tools.impl.tinker.commands.tinker-command.msg.title"),
                        MiniText.mm(Strings.text("build.tools.impl.tinker.commands.tinker-command.msg.description", "name", tinkered.getNameMM())),
                        SoundEvent.ENTITY_ITEM_PICKUP, 0.8);
            }
        }, blockStateArg);
    }

    @Override
    public List<ToolOperationUsage> getUsages() {
        return Arrays.asList(
                new ToolOperationUsage(Strings.text("build.tools.impl.tinker.commands.tinker-command.usage.label"),
                        Strings.text("build.tools.impl.tinker.commands.tinker-command.usage.description"))
        );
    }
}
