package com.mythicmc.sandboxmc.engine.preset;

import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.engine.editor.BodyMenu;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;
import java.util.function.Consumer;

/** Like FunctionMenu but over a PresetLibrary; the editor's Back persists the library before returning here. */
public final class PresetMenu extends BodyMenu {

    private final PresetLibrary library;

    /** house is the editor and preview context and may be null. */
    public PresetMenu(Engine engine, PresetLibrary library, House house, String name, Consumer<Player> back) {
        super("engine.preset.preset-menu", ChestSize.FOUR, engine, house, name, back);
        this.library = library;
    }

    @Override
    protected void registerButtons() {
        editButton(11, Material.BUNDLE, "#d98cff"); // orchid - the preset theme
        button(13, Material.FIREWORK_ROCKET, TEST, "preview", p -> run(p, "preview"));
        registerCommon(12, 15, 14);
    }

    @Override protected List<ActionInstance> body() { return library.get(name); }
    @Override protected boolean rename(String to) { return library.rename(name, to); }
    @Override protected boolean duplicate(String to) { return library.duplicate(name, to); }
    @Override protected void delete(Player player) { library.delete(name); }
    @Override protected BodyMenu named(String to) { return new PresetMenu(engine, library, house, to, back); }
    @Override protected void edited() { library.save(); }

    /**
     * Re-checked here, not only in the menu gate: a preset body is engine code run against the house the player
     * stands in (set_block writes there, call_function runs that owner's functions), and a personal preset can be
     * authored by anyone.
     */
    @Override
    protected boolean mayRun(Player player) {
        if (Access.can(player, Capability.SCRIPTING)) {
            return true;
        }
        Sounds.fail(player);
        Msg.cant(player, text("preview.forbidden"));
        return false;
    }
}
