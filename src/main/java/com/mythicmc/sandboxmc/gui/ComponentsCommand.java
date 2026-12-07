package com.mythicmc.sandboxmc.gui;

import com.mythicmc.sandboxmc.command.SandboxCommands;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.house.HouseManager;

public final class ComponentsCommand extends SandboxCommands.HouseEditorCommand<GuiComponent> {
    public ComponentsCommand(Engine engine, HouseManager houses, ComponentStore components) {
        super("gui.components-command", "not-own-sandbox", houses, components::components,
                (player, house) -> new ComponentsMenu(engine, components, house, 0).display(player),
                (player, house, component) -> new ComponentEditMenu(engine, house, components, component,
                        p -> new ComponentsMenu(engine, components, house, 0).display(p)).display(player),
                "components", "component");
    }
}
