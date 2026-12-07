package com.mythicmc.sandboxmc.gui;

import com.mythicmc.sandboxmc.command.SandboxCommands;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.house.HouseManager;

public final class GuisCommand extends SandboxCommands.HouseEditorCommand<CustomGui> {
    public GuisCommand(Engine engine, HouseManager houses, GuiStore guis, ComponentStore components) {
        super("gui.guis-command", "not-your-sandbox", houses, guis::guis,
                (player, house) -> new GuisMenu(engine, houses, guis, components, house, 0).display(player),
                (player, house, gui) -> new GuiEditMenu(engine, houses, house, guis, components, gui).display(player),
                "guis", "customgui");
    }
}
