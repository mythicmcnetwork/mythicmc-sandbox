package com.mythicmc.sandboxmc.gui;

import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.engine.GuiService;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;

import java.util.Collection;
import java.util.List;

/** A GUI opened outside any house has no components to read, so it is declined with a message. */
public final class GuiServiceImpl implements GuiService {

    private final Engine engine;
    private final GuiStore guis;
    private final ComponentStore components;

    public GuiServiceImpl(Engine engine, GuiStore guis, ComponentStore components) {
        this.engine = engine;
        this.guis = guis;
        this.components = components;
    }

    @Override
    public void open(Player player, House house, String guiId, ActionContext ctx) {
        if (player == null) {
            return;
        }
        if (house == null) {
            Msg.cant(player, Strings.text("gui.gui-service-impl.no-house"));
            return;
        }
        CustomGui gui = guis.get(house, guiId);
        if (gui == null) {
            Msg.fail(player, Strings.text("gui.gui-service-impl.not-found"));
            return;
        }
        new CustomGuiMenu(engine, house, gui, components).display(player);
    }

    @Override
    public Collection<String> ids(House house) {
        return house == null ? List.of() : List.copyOf(guis.guis(house).keySet());
    }
}
