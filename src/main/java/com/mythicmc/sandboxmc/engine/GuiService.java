package com.mythicmc.sandboxmc.engine;

import com.mythicmc.sandboxmc.house.House;
import net.minestom.server.entity.Player;

import java.util.Collection;
import java.util.List;

public interface GuiService {

    void open(Player player, House house, String guiId, ActionContext ctx);

    Collection<String> ids(House house);

    static GuiService noop() {
        return new GuiService() {
            @Override public void open(Player player, House house, String guiId, ActionContext ctx) { }
            @Override public Collection<String> ids(House house) { return List.of(); }
        };
    }
}
