package com.mythicmc.sandboxmc.engine.editor;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.engine.preset.PresetLibrary;
import com.mythicmc.sandboxmc.engine.preset.Presets;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;

/** Right-click removes (ConfirmMenu). Also inserts presets and saves the list as one. */
public final class ActionListEditor extends ListEditor<ActionInstance, ActionType> {

    private static final String PRESET = "<#d98cff>"; // orchid - matches the preset theme

    public ActionListEditor(Engine engine, House house, String title, List<ActionInstance> list,
                            int page, Consumer<Player> back) {
        this(engine, house, title, list, page, back, null);
    }

    public ActionListEditor(Engine engine, House house, String title, List<ActionInstance> list,
                            int page, Consumer<Player> back, Runnable onChange) {
        super("engine.editor.action-list-editor", "picker.add-action", "click-remove", engine, house, title, list,
                back, onChange);
    }

    @Override String typeId(ActionInstance instance) { return instance.typeId; }
    @Override JsonObject params(ActionInstance instance) { return instance.params; }
    @Override ActionType type(String typeId) { return engine.action(typeId); }
    @Override Collection<ActionType> types() { return engine.actions(); }
    @Override ActionInstance create(ActionType type) { return new ActionInstance(type.id(), new JsonObject()); }
    @Override void rightClick(Player player, ActionInstance instance) { confirmRemove(player, instance); }

    @Override
    void registerExtras() {
        reg(50, new MenuButton(() -> button(Material.BUNDLE, PRESET, "render-insert-preset"),
                (p, c) -> openInsertPreset(p)));
        reg(51, new MenuButton(() -> button(Material.BUNDLE, PRESET, "render-save-as-preset"),
                (p, c) -> openSaveAsPreset(p)));
    }

    private void openInsertPreset(Player player) {
        List<Presets.PresetRef> refs = SandboxServices.presets().librariesFor(player, house).stream()
                .flatMap(lib -> lib.names().stream().map(name -> new Presets.PresetRef(lib, name))).toList();
        if (refs.isEmpty()) {
            Sounds.fail(player);
            Msg.tip(player, text("msg.no-presets"));
            reopen(player);
            return;
        }
        new PickerMenu<>(text("picker.insert-preset.title"), refs, 0,
                ref -> ref.name() + " <dark_gray>[" + ref.library().label() + "]", ref -> ref.library().icon(),
                text("picker.insert-preset.action"), text("picker.back"), (p, ref) -> {
            List<ActionInstance> body = ref.library().get(ref.name());
            if (body == null || body.isEmpty()) {
                Sounds.fail(p);
                Msg.cant(p, text("msg.preset-empty"));
                reopen(p);
                return;
            }
            list.addAll(Presets.deepCopy(body));
            Sounds.success(p);
            announce(p, Msg.SUCCESS, body.size() == 1 ? "pasted-one" : "pasted-many",
                    "count", body.size(), "name", MiniText.escape(ref.name()));
            reopen(p);
        }, this::reopen).open(player);
    }

    private void openSaveAsPreset(Player player) {
        if (list.isEmpty()) {
            Sounds.fail(player);
            Msg.cant(player, text("msg.no-actions"));
            reopen(player);
            return;
        }
        List<PresetLibrary> libs = SandboxServices.presets().librariesFor(player, house);
        if (libs.size() == 1) {
            promptSaveName(player, libs.get(0));
            return;
        }
        new PickerMenu<>(text("picker.save-to.title"), libs, 0, PresetLibrary::label, PresetLibrary::icon,
                text("picker.save-to.action"), text("picker.back"), this::promptSaveName, this::reopen).open(player);
    }

    private void promptSaveName(Player player, PresetLibrary library) {
        SignUX.display(player, SignUX.inputLines(text("sign.preset-name")), inputs -> {
            String name = inputs[0].trim();
            if (name.isEmpty() || library.exists(name)) {
                Sounds.fail(player);
                if (!name.isEmpty()) {
                    Msg.fail(player, text("msg.duplicate", "library", library.label(), "name", name));
                }
                reopen(player);
                return;
            }
            library.create(name).addAll(Presets.deepCopy(list));
            library.save();
            Sounds.success(player);
            Msg.changed(player, Msg.SUCCESS, "engine.editor.action-list-editor.feedback.subject-preset",
                    list.size() == 1 ? "engine.editor.action-list-editor.feedback.stored-one"
                            : "engine.editor.action-list-editor.feedback.stored-many",
                    "count", list.size(), "library", MiniText.escape(library.label()), "name", MiniText.escape(name));
            reopen(player);
        });
    }
}
