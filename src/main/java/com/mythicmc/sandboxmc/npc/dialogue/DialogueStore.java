package com.mythicmc.sandboxmc.npc.dialogue;

import com.google.gson.reflect.TypeToken;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.util.HouseIdStore;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** Per-house dialogue persistence; every mutation persists immediately. */
public final class DialogueStore extends HouseIdStore<Dialogue> {

    public DialogueStore(Path root) {
        super(root, "dialogues", new TypeToken<LinkedHashMap<String, Dialogue>>() {}.getType());
    }

    public Map<String, Dialogue> dialogues(House house) {
        return all(house);
    }

    public Dialogue create(House house, String id) {
        return put(house, id, new Dialogue(id));
    }
}
