package com.mythicmc.sandboxmc.build.commands.masks.api;

import com.mythicmc.sandboxmc.build.masks.MaskType;
import net.minestom.server.command.builder.Command;

public class MaskItemCommand<T extends MaskType> extends Command {
    protected final T mask;

    public MaskItemCommand(T mask) {
        super(mask.getCommandLabel());
        this.mask = mask;
    }
}
