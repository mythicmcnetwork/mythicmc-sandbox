package com.mythicmc.sandboxmc.build.patterns.impl.grid;

import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.PatternType;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.build.support.Axis;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.support.io.MinecraftCodec;
import com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream;
import com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class GridPattern extends CreativePattern {
    private final CreativePattern lines;
    private final CreativePattern inBetween;
    private final Map<Axis, GridAxis> axis;
    private final boolean open;

    public GridPattern(CreativePattern lines, CreativePattern inBetween, Map<Axis, GridAxis> axis, boolean open) {
        super(PatternType.GRID);
        this.lines = lines;
        this.inBetween = inBetween;
        this.axis = new HashMap<>(axis);
        this.open = open;
    }

    public GridPattern() {
        super(PatternType.GRID);
        this.lines = new SingleBlockPattern(Block.STONE);
        this.inBetween = new SingleBlockPattern(Block.AIR);
        this.axis = new HashMap<>();
        for (Axis axe : Axis.values()) {
            axis.put(axe, GridAxis.createDefault(axe));
        }
        this.open = true;
    }

    public CreativePattern getLines() {
        return lines;
    }

    public GridPattern withLines(CreativePattern lines) {
        return new GridPattern(lines, inBetween, axis, open);
    }

    public CreativePattern getInBetween() {
        return inBetween;
    }

    public GridPattern withInBetween(CreativePattern inBetween) {
        return new GridPattern(lines, inBetween, axis, open);
    }

    public GridAxis getAxis(Axis axis) {
        return this.axis.computeIfAbsent(axis, GridAxis::createDefault);
    }

    public GridPattern withAxis(GridAxis gridAxis) {
        Map<Axis, GridAxis> axisCopy = new HashMap<>(this.axis);
        axisCopy.put(gridAxis.axis(), gridAxis);
        return new GridPattern(lines, inBetween, axisCopy, open);
    }

    public boolean isOpen() {
        return open;
    }

    public GridPattern withOpen(boolean open) {
        return new GridPattern(lines, inBetween, axis, open);
    }

    @Override
    public String labelMM() {
        return Strings.text("build.patterns.impl.grid.grid-pattern.label");
    }

    @Override
    public Lore lore() {
        Lore lore = new Lore();
        lore.add(MiniText.mm(Strings.text("build.patterns.impl.grid.grid-pattern.lines-lore", "label", lines.labelMM())));
        lore.add(MiniText.mm(Strings.text("build.patterns.impl.grid.grid-pattern.in-between-lore", "label", inBetween.labelMM())));
        return lore;
    }

    @Override
    public CreativePattern compute(Instance instance, Point blockPos) {
        int linesCrossed = 0;
        for (Axis axe : Axis.values()) {
            if (axis.computeIfAbsent(axe, GridAxis::createDefault).isOnTheLine(blockPos)) {
                ++linesCrossed;
            }
        }

        if (linesCrossed == 0) {
            return inBetween;
        }
        int required = open ? 2 : 1;
        return linesCrossed >= required ? lines : inBetween;
    }

    @Override
    public CreativePattern copy() {
        return new GridPattern(lines.copy(), inBetween.copy(), axis, open);
    }

    @Override
    public boolean canBePickedUp() {
        return true;
    }

    public static final Codec CODEC = new Codec();
    public static class Codec implements MinecraftCodec<GridPattern> {
        @Override
        public void encode(GridPattern pattern, MinecraftOutputStream out) throws IOException {
            out.write(pattern.lines, CreativePattern.CODEC);
            out.write(pattern.inBetween, CreativePattern.CODEC);
            for (Axis axis : Axis.values()) {
                out.write(pattern.axis.computeIfAbsent(axis, GridAxis::createDefault), GridAxis.CODEC);
            }
            out.writeBoolean(pattern.open);
        }

        @Override
        public GridPattern decode(MinecraftInputStream in) throws IOException {
            CreativePattern lines = in.read(CreativePattern.CODEC);
            CreativePattern inBetween = in.read(CreativePattern.CODEC);
            Map<Axis, GridAxis> axises = new HashMap<>(3);
            for (Axis axis : Axis.values()) {
                axises.put(axis, in.read(GridAxis.CODEC));
            }
            return new GridPattern(lines, inBetween, axises, in.readBoolean());
        }
    }
}
