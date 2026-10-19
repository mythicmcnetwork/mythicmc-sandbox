package com.mythicmc.sandboxmc.build.tools.impl.shape.spike.commands;

import com.mythicmc.sandboxmc.build.commands.tools.api.give.ToolItemCommand;
import com.mythicmc.sandboxmc.build.tools.impl.shape.spike.SpikeTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.spike.menu.SpikeToolMenu;

public class SpikeItemCommand extends ToolItemCommand<SpikeTool> {
    public SpikeItemCommand(SpikeTool tool) {
        super(tool);

        addSyntaxBlockToFillWith();

        addSyntaxNumber("radius", "spike base radius", SpikeToolMenu.RADIUS);
        addSyntaxNumber("height", "spike height", SpikeToolMenu.HEIGHT);
        addSyntaxNumber("chunkiness", "spike base chunkiness", SpikeToolMenu.CHUNKINESS);
        addSyntaxToggleSetting("hollow", SpikeToolMenu.HOLLOW);
        addSyntaxToggleSetting("centered", SpikeToolMenu.CENTERED);
    }
}
