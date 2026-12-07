package com.mythicmc.sandboxmc.engine.preset;

import com.mythicmc.sandboxmc.engine.ActionInstance;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * A named reusable action bundle (same shape as a function body) over one name-to-body map. The map supplier
 * returns null while the owning house's data is not loaded. save() is the hook the editor calls after mutating a
 * body in place; the CRUD ops below already persist.
 */
public final class PresetLibrary {

    private final String label;
    private final Material icon;
    private final Supplier<Map<String, List<ActionInstance>>> map;
    private final Object lock;
    private final Runnable save;

    PresetLibrary(String label, Material icon, Supplier<Map<String, List<ActionInstance>>> map, Object lock,
                  Runnable save) {
        this.label = label;
        this.icon = icon;
        this.map = map;
        this.lock = lock;
        this.save = save;
    }

    public String label() { return label; }
    public Material icon() { return icon; }
    public void save() { save.run(); }

    public Collection<String> names() {
        Map<String, List<ActionInstance>> m = map.get();
        return m == null ? List.of() : new ArrayList<>(m.keySet());
    }

    public List<ActionInstance> get(String name) {
        Map<String, List<ActionInstance>> m = map.get();
        return m == null ? null : m.get(name);
    }

    public boolean exists(String name) {
        Map<String, List<ActionInstance>> m = map.get();
        return m != null && m.containsKey(name);
    }

    public List<ActionInstance> create(String name) {
        List<ActionInstance> body;
        synchronized (lock) {
            Map<String, List<ActionInstance>> m = map.get();
            body = m == null ? null : m.computeIfAbsent(name, k -> new ArrayList<>());
        }
        save();
        return body;
    }

    public void delete(String name) {
        synchronized (lock) {
            Map<String, List<ActionInstance>> m = map.get();
            if (m != null) m.remove(name);
        }
        save();
    }

    public boolean rename(String from, String to) {
        boolean ok;
        synchronized (lock) {
            ok = rename(map.get(), from, to);
        }
        if (ok) save();
        return ok;
    }

    public boolean duplicate(String from, String to) {
        boolean ok;
        synchronized (lock) {
            ok = duplicate(map.get(), from, to);
        }
        if (ok) save();
        return ok;
    }

    /** Renames in place keeping the order; false if the source is missing, the names match, or the target is taken. */
    public static boolean rename(Map<String, List<ActionInstance>> m, String from, String to) {
        if (m == null || to == null || from.equals(to) || !m.containsKey(from) || m.containsKey(to)) {
            return false;
        }
        Map<String, List<ActionInstance>> rebuilt = new LinkedHashMap<>();
        m.forEach((name, body) -> rebuilt.put(name.equals(from) ? to : name, body));
        m.clear();
        m.putAll(rebuilt);
        return true;
    }

    /** Appends a deep copy; false if the source is missing or the target is blank or taken. */
    public static boolean duplicate(Map<String, List<ActionInstance>> m, String from, String to) {
        if (m == null || to == null || to.isEmpty() || !m.containsKey(from) || m.containsKey(to)) {
            return false;
        }
        m.put(to, Presets.deepCopy(m.get(from)));
        return true;
    }
}
