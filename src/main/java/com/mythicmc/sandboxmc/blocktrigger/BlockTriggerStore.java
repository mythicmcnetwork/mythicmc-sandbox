package com.mythicmc.sandboxmc.blocktrigger;

import com.google.gson.reflect.TypeToken;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.util.HouseJsonStore;
import com.mythicmc.sandboxmc.util.HouseDataArchive;
import com.mythicmc.sandboxmc.engine.Behaviour;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Point;

import java.lang.reflect.Type;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

public final class BlockTriggerStore {

    private static final Type MAP_TYPE = new TypeToken<LinkedHashMap<String, BlockTrigger>>() {}.getType();

    private final HouseJsonStore<Map<String, BlockTrigger>> files;

    public HouseDataArchive.Store archiveStore() {
        return files;
    }

    public BlockTriggerStore(Path dir) {
        this.files = new HouseJsonStore<>(dir, "block triggers", MAP_TYPE, LinkedHashMap::new,
                UnaryOperator.identity(), BlockTriggerStore::withoutEmpty);
    }

    public BlockTrigger get(House house, Point pos) {
        Map<String, BlockTrigger> m = files.get(house);
        return m == null ? null : m.get(BlockTrigger.key(pos));
    }

    public BlockTrigger getOrCreate(House house, Point pos) {
        synchronized (files) {
            Map<String, BlockTrigger> m = files.get(house);
            return m == null ? null : m.computeIfAbsent(BlockTrigger.key(pos), k -> new BlockTrigger());
        }
    }

    public void delete(House house, Point pos) {
        synchronized (files) {
            Map<String, BlockTrigger> m = files.get(house);
            if (m != null) {
                m.remove(BlockTrigger.key(pos));
            }
        }
    }

    /** Every wired position with a behaviour on this trigger. */
    public List<BlockVec> positions(House house, String triggerId) {
        List<BlockVec> found = new ArrayList<>();
        synchronized (files) {
            Map<String, BlockTrigger> m = files.get(house);
            if (m == null) {
                return found;
            }
            m.forEach((key, trigger) -> {
                if (trigger == null || trigger.behaviours == null) {
                    return;
                }
                for (Behaviour behaviour : new ArrayList<>(trigger.behaviours)) {
                    if (behaviour != null && behaviour.trigger != null && triggerId.equals(behaviour.trigger.typeId)) {
                        String[] xyz = key.split(":");
                        found.add(new BlockVec(Integer.parseInt(xyz[0]), Integer.parseInt(xyz[1]), Integer.parseInt(xyz[2])));
                        return;
                    }
                }
            });
        }
        return found;
    }

    public void save(House house) {
        files.save(house);
    }

    public void saveAll() {
        files.saveAll();
    }

    private static Map<String, BlockTrigger> withoutEmpty(Map<String, BlockTrigger> triggers) {
        Map<String, BlockTrigger> pruned = new LinkedHashMap<>();
        triggers.forEach((pos, trigger) -> {
            if (trigger != null && !trigger.isEmpty()) {
                pruned.put(pos, trigger);
            }
        });
        return pruned;
    }
}
