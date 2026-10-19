package com.mythicmc.sandboxmc.engine;

import com.mythicmc.sandboxmc.house.House;
import net.minestom.server.entity.Player;

import java.util.Collection;
import java.util.List;

public interface DialogueService {

    void open(Player player, House house, String dialogueId, ActionContext ctx);

    Collection<String> ids(House house);

    default boolean isOpen(Player player) {
        return false;
    }

    static DialogueService noop() {
        return new DialogueService() {
            @Override public void open(Player player, House house, String dialogueId, ActionContext ctx) { }
            @Override public Collection<String> ids(House house) { return List.of(); }
        };
    }
}
