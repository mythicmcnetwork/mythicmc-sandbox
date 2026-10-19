package com.mythicmc.sandboxmc.engine.preset;

import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import net.minestom.server.entity.Player;

import java.util.ArrayList;
import java.util.List;

/** Facade over the house and personal libraries; librariesFor says which a player may use right now. */
public final class Presets {

    private final HousePresetStore houseStore;
    private final PlayerPresetStore playerStore;

    public PlayerPresetStore playerStore() {
        return playerStore;
    }

    public Presets(HousePresetStore houseStore, PlayerPresetStore playerStore) {
        this.houseStore = houseStore;
        this.playerStore = playerStore;
    }

    /**
     * House library first (only when they may manage the house they stand in), then their personal library.
     */
    public List<PresetLibrary> librariesFor(Player player, House house) {
        List<PresetLibrary> libs = new ArrayList<>();
        if (house != null && Access.can(player, Capability.SCRIPTING)) {
            libs.add(houseStore.library(house));
        }
        libs.add(playerStore.library(player.getUuid()));
        return libs;
    }

    public void saveAll() {
        houseStore.saveAll();
        playerStore.saveAll();
    }

    public static List<ActionInstance> deepCopy(List<ActionInstance> source) {
        List<ActionInstance> copy = new ArrayList<>(source.size());
        for (ActionInstance a : source) {
            copy.add(new ActionInstance(a.typeId, a.params == null ? null : a.params.deepCopy()));
        }
        return copy;
    }

    public record PresetRef(PresetLibrary library, String name) {
    }
}
