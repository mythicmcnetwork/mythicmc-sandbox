package com.mythicmc.sandboxmc.core.gui.states;

import net.minestom.server.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

public class ButtonStateTracker {
    private final Function<Player, ButtonState> stateFunction;
    private final Map<UUID, ButtonState> stateByPlayer;

    public ButtonStateTracker(Function<Player, ButtonState> stateFunction) {
        this(stateFunction, 10_000);
    }

    public ButtonStateTracker(Function<Player, ButtonState> stateFunction, long retentionMs) {
        this.stateFunction = stateFunction;
        this.stateByPlayer = new ConcurrentHashMap<>();
    }

    public boolean checkChanged(Player player) {
        ButtonState oldState = stateByPlayer.get(player.getUuid());
        ButtonState newState = stateFunction.apply(player);

        stateByPlayer.put(player.getUuid(), newState);

        if (oldState == null) {
            return false;
        }

        return oldState != newState;
    }
}
