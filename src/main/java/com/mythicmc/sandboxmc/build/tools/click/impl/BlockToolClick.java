package com.mythicmc.sandboxmc.build.tools.click.impl;

import com.mythicmc.sandboxmc.build.tools.click.ToolClick;
import com.mythicmc.sandboxmc.build.tools.click.ToolClickSide;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class BlockToolClick extends ToolClick {
    private final Point blockPosition;
    private final Vec cursorPosition;

    public BlockToolClick(ToolClickSide side, ItemStack item, Point blockPosition, @Nullable Vec cursorPosition) {
        super(side, item);
        this.blockPosition = blockPosition;
        this.cursorPosition = cursorPosition;
    }

    public Point blockPosition() {
        return blockPosition;
    }

    @Nullable
    public Vec cursorPosition() {
        return cursorPosition;
    }
}
