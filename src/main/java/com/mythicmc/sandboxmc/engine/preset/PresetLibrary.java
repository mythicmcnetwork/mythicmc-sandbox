package com.mythicmc.sandboxmc.engine.preset;

import com.mythicmc.sandboxmc.engine.ActionInstance;
import net.minestom.server.item.Material;

import java.util.Collection;
import java.util.List;

/**
 * A named reusable action bundle (same shape as a function body). save() is the hook the editor calls after
 * mutating a body in place; CRUD ops already persist.
 */
public interface PresetLibrary {

    String label();

    Material icon();

    Collection<String> names();

    List<ActionInstance> get(String name);

    boolean exists(String name);

    List<ActionInstance> create(String name);

    void delete(String name);

    boolean rename(String from, String to);

    boolean duplicate(String from, String to);

    void save();
}
