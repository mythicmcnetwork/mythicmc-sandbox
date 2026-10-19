package com.mythicmc.sandboxmc.build.masks.impl.proximity.command;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.masks.api.MaskItemCommand;
import com.mythicmc.sandboxmc.build.commands.masks.api.MaskItemExecutor;
import com.mythicmc.sandboxmc.build.masks.impl.proximity.ProximityAxis;
import com.mythicmc.sandboxmc.build.masks.impl.proximity.ProximityMask;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.command.builder.arguments.ArgumentEnum;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.number.ArgumentInteger;

public class ProximityMaskCommand extends MaskItemCommand<ProximityMask> {
    public ProximityMaskCommand(ProximityMask mask) {
        super(mask);
        ArgumentInteger rangeArg = ArgumentType.Integer("range (manhattan)");
        addSyntax(new MaskItemExecutor<>(mask) {
            @Override
            public void modifyData(BuildPlayer player, ProximityMask.Data data, CommandContext context) {
                int range = context.get(rangeArg);
                data.setRange(range);
            }
        }, rangeArg);

        ArgumentEnum<ProximityAxis> axisArg = ArgumentType.Enum("axis restraint", ProximityAxis.class);
        addSyntax(new MaskItemExecutor<>(mask) {
            @Override
            public void modifyData(BuildPlayer player, ProximityMask.Data data, CommandContext context) {
                int range = context.get(rangeArg);
                data.setRange(range);

                ProximityAxis axis = context.get(axisArg);
                data.setAxis(axis);
            }
        }, rangeArg, axisArg);
    }
}
