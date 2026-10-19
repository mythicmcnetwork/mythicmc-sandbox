package com.mythicmc.sandboxmc.schedule;

import com.google.gson.reflect.TypeToken;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.util.HouseJsonStore;
import com.mythicmc.sandboxmc.util.HouseDataArchive;

import java.lang.reflect.Type;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** The live list is handed out for in-place editing; every discrete change persists immediately. */
public final class ScheduleStore {

    private static final Type LIST_TYPE = new TypeToken<ArrayList<Schedule>>() {}.getType();

    private final HouseJsonStore<List<Schedule>> files;

    public HouseDataArchive.Store archiveStore() {
        return files;
    }

    public ScheduleStore(Path dir) {
        this.files = new HouseJsonStore<>(dir, "schedules", LIST_TYPE, ArrayList::new);
    }

    public List<Schedule> get(House house) {
        List<Schedule> list = files.get(house);
        return list == null ? List.of() : list;
    }

    public void add(House house, Schedule schedule) {
        synchronized (files) {
            get(house).add(schedule);
        }
        save(house);
    }

    public void remove(House house, Schedule schedule) {
        synchronized (files) {
            get(house).remove(schedule);
        }
        save(house);
    }

    public void save(House house) {
        files.save(house);
    }

    public void saveAll() {
        files.saveAll();
    }
}
