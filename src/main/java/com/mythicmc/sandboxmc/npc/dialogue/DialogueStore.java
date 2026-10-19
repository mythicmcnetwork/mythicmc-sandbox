package com.mythicmc.sandboxmc.npc.dialogue;

import com.google.gson.reflect.TypeToken;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.util.HouseJsonStore;
import com.mythicmc.sandboxmc.util.HouseDataArchive;

import java.lang.reflect.Type;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** Per-house dialogue persistence; every mutation persists immediately. */
public final class DialogueStore {

    private static final Type MAP_TYPE = new TypeToken<LinkedHashMap<String, Dialogue>>() {}.getType();

    private final HouseJsonStore<Map<String, Dialogue>> files;

    public HouseDataArchive.Store archiveStore() {
        return files;
    }

    public DialogueStore(Path root) {
        this.files = new HouseJsonStore<>(root, "dialogues", MAP_TYPE, LinkedHashMap::new);
    }

    public Map<String, Dialogue> dialogues(House house) {
        return files.get(house);
    }

    public Dialogue get(House house, String id) {
        return dialogues(house).get(id);
    }

    public Dialogue create(House house, String id) {
        Dialogue dialogue = new Dialogue(id);
        dialogues(house).put(id, dialogue);
        save(house);
        return dialogue;
    }

    public void delete(House house, String id) {
        dialogues(house).remove(id);
        save(house);
    }

    public void save(House house) {
        files.save(house);
    }

    public void saveAll() {
        files.saveAll();
    }
}
