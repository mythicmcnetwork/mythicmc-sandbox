package com.mythicmc.sandboxmc.build.tools.impl.copypaste.commands;

import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.support.Axis;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.CopyPasteTool;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.coordinate.Vec;
import org.jetbrains.annotations.NotNull;

/** WorldEdit's //flip: mirrors the held copy-paste tool's clip, along the axis you face unless one is given. */
public class FlipCommand extends Command {
    public FlipCommand(CopyPasteTool tool) {
        super("/flip", "/mirror");
        ItemFlipAxisExecutor flipX = new ItemFlipAxisExecutor(tool, Axis.X);
        ItemFlipAxisExecutor flipZ = new ItemFlipAxisExecutor(tool, Axis.Z);

        setDefaultExecutor(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                Vec look = player.getLookVec();
                (Math.abs(look.x()) >= Math.abs(look.z()) ? flipX : flipZ).apply(player, context);
            }
        });
        addSyntax(flipX, flipX.getArg());
        addSyntax(flipZ, flipZ.getArg());
    }
}
