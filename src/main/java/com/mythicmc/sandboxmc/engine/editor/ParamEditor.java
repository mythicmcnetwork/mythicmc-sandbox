package com.mythicmc.sandboxmc.engine.editor;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.chat.ChatInput;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.ConditionInstance;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.engine.MatchMode;
import com.mythicmc.sandboxmc.engine.NestedList;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.engine.ParamType;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.menu.MaterialPickerMenu;
import com.mythicmc.sandboxmc.particle.ParticleChooser;
import com.mythicmc.sandboxmc.particle.ParticleSpec;
import com.mythicmc.sandboxmc.particle.ParticleSpecActions;
import com.mythicmc.sandboxmc.particle.ParticleTypePicker;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.sound.SoundPicker;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.sound.Tune;
import com.mythicmc.sandboxmc.sound.TuneActions;
import com.mythicmc.sandboxmc.sound.TuneChooser;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Values are stored as plain JSON primitives keyed by ParamSpec.key(). */
public final class ParamEditor {

    private ParamEditor() {
    }

    public static void edit(Player player, Engine engine, House house, ParamSpec spec,
                            JsonObject params, Runnable reopen) {
        edit(player, engine, house, spec, params, reopen, null);
    }

    /**
     * flush is a pure write-back (no reopen) that re-serialises params onto the owner. Nested list params
     * chain it, so an edit at any depth persists immediately, Esc included.
     */
    public static void edit(Player player, Engine engine, House house, ParamSpec spec,
                            JsonObject params, Runnable reopen, Runnable flush) {
        String key = spec.key();
        String current = raw(spec, params);
        switch (spec.type()) {
            case STRING, STAT_KEY -> signEdit(player, spec.label(), current, text -> {
                params.addProperty(key, text);
                Sounds.success(player);
                reopen.run();
            });
            case TEXT -> ChatInput.open(player,
                    Strings.text("engine.editor.param-editor.prompt.text", "label", spec.label()),
                    current, text -> {
                if (text != null) {
                    params.addProperty(key, text);
                    Sounds.success(player);
                }
                reopen.run();
            });
            case EXPRESSION -> ChatInput.open(player,
                    Strings.text("engine.editor.param-editor.prompt.expression", "label", spec.label()),
                    current, text -> {
                        if (text != null) {
                            params.addProperty(key, text);
                            // Flag a syntax error but store it anyway, so a half-typed formula doesn't lock
                            // the builder out.
                            if (com.mythicmc.sandboxmc.engine.expr.ExprEval.valid(text)) {
                                Sounds.success(player);
                            } else {
                                Sounds.fail(player);
                                com.mythicmc.sandboxmc.text.Msg.send(player,
                                        com.mythicmc.sandboxmc.text.Msg.FAIL,
                                        Strings.text("engine.editor.param-editor.prompt.expression-error"));
                            }
                        }
                        reopen.run();
                    });
            case INT -> signEdit(player, spec.label(), current, text -> {
                try {
                    params.addProperty(key, Long.parseLong(text.trim()));
                    Sounds.success(player);
                } catch (NumberFormatException e) {
                    Sounds.fail(player);
                }
                reopen.run();
            });
            case DOUBLE -> signEdit(player, spec.label(), current, text -> {
                try {
                    params.addProperty(key, Double.parseDouble(text.trim()));
                    Sounds.success(player);
                } catch (NumberFormatException e) {
                    Sounds.fail(player);
                }
                reopen.run();
            });
            case BOOLEAN -> {
                boolean now = current != null && Boolean.parseBoolean(current);
                params.addProperty(key, !now);
                Sounds.click(player);
                reopen.run();
            }
            case MATERIAL -> new MaterialPickerMenu(0, "",
                    (p, mat) -> {
                        params.addProperty(key, mat.key().asString());
                        Sounds.success(p);
                        reopen.run();
                    },
                    p -> reopen.run()).open(player);
            case ENUM -> openChoice(player,
                    Strings.text("engine.editor.param-editor.picker.choose", "label", spec.label()),
                    spec.enumValues(), key, params, reopen);
            case DIALOGUE -> openIdsOrType(player, engine, house, spec, key, params, reopen,
                    new ArrayList<>(engine.dialogue().ids(house)),
                    Strings.text("engine.editor.param-editor.picker.dialogue"));
            case FUNCTION -> openIdsOrType(player, engine, house, spec, key, params, reopen,
                    new ArrayList<>(engine.functions().names(house)),
                    Strings.text("engine.editor.param-editor.picker.function"));
            case GUI -> openIdsOrType(player, engine, house, spec, key, params, reopen,
                    new ArrayList<>(engine.gui().ids(house)),
                    Strings.text("engine.editor.param-editor.picker.gui"));
            case CINEMATIC -> openIdsOrType(player, engine, house, spec, key, params, reopen,
                    new ArrayList<>(engine.cinematics().names(house)),
                    Strings.text("engine.editor.param-editor.picker.cinematic"));
            case PARTICLE -> ParticleChooser.open(player, house, ParticleSpecActions.fromParams(params),
                    chosen -> {
                        // A PARTICLE param owns several fields on the params object, not a single key.
                        ParticleSpecActions.writeParams(params, chosen);
                        Sounds.success(player);
                        reopen.run();
                    },
                    p -> reopen.run());
            case SOUND -> TuneChooser.open(player, house, TuneActions.fromParams(params),
                    chosen -> {
                        // A SOUND param owns a whole tune (its notes array), not a single key.
                        TuneActions.writeParams(params, chosen);
                        Sounds.success(player);
                        reopen.run();
                    },
                    p -> reopen.run());
            case ACTION_LIST -> {
                // Re-serialise onto params on every change, chaining the parent's flush so a change at any
                // depth reaches the owner.
                List<ActionInstance> nested = NestedList.readActions(params, key);
                Runnable writeBack = () -> {
                    NestedList.writeActions(params, key, nested);
                    if (flush != null) {
                        flush.run();
                    }
                };
                new ActionListEditor(engine, house, spec.label(), nested, 0,
                        p -> { writeBack.run(); reopen.run(); }, writeBack).open(player);
            }
            case CONDITION_LIST -> {
                // Match mode is stored under key + "_match".
                List<ConditionInstance> nested = NestedList.readConditions(params, key);
                Runnable writeBack = () -> {
                    NestedList.writeConditions(params, key, nested);
                    if (flush != null) {
                        flush.run();
                    }
                };
                String matchKey = key + "_match";
                Supplier<MatchMode> mode = () -> "ANY".equalsIgnoreCase(rawString(params, matchKey, "ALL"))
                        ? MatchMode.ANY : MatchMode.ALL;
                Consumer<MatchMode> setMode = m -> params.addProperty(matchKey, m.name());
                new ConditionListEditor(engine, house, spec.label(), nested, mode, setMode, 0,
                        p -> { writeBack.run(); reopen.run(); }, writeBack).open(player);
            }
        }
    }

    private static String rawString(JsonObject params, String key, String def) {
        if (params != null && params.has(key) && !params.get(key).isJsonNull()) {
            try {
                return params.get(key).getAsString();
            } catch (Exception e) {
                return def;
            }
        }
        return def;
    }

    public static String raw(ParamSpec spec, JsonObject params) {
        if (params != null && params.has(spec.key())) {
            JsonElement el = params.get(spec.key());
            // Nested lists store arrays here and getAsString() on those throws, which locked the param
            // tile.
            if (el != null && el.isJsonPrimitive()) {
                return el.getAsString();
            }
        }
        String def = spec.def();
        return def == null || def.isEmpty() ? null : def;
    }

    public static String display(ParamSpec spec, JsonObject params) {
        if (spec.type() == ParamType.PARTICLE) {
            ParticleSpec s = ParticleSpecActions.fromParams(params);
            String shape = s.shapeEnum().displayName().toLowerCase(Locale.ROOT);
            return Strings.text("engine.editor.param-editor.display.particle", "label", spec.label(),
                    "shape", shape, "particle", ParticleTypePicker.prettyName(s.particle));
        }
        if (spec.type() == ParamType.ACTION_LIST) {
            int n = NestedList.readActions(params, spec.key()).size();
            return n == 1
                    ? Strings.text("engine.editor.param-editor.display.action-list.one", "label", spec.label(),
                            "count", n)
                    : Strings.text("engine.editor.param-editor.display.action-list.many", "label", spec.label(),
                            "count", n);
        }
        if (spec.type() == ParamType.CONDITION_LIST) {
            int n = NestedList.readConditions(params, spec.key()).size();
            String matchKey = spec.key() + "_match";
            String matchMode = "ANY".equalsIgnoreCase(rawString(params, matchKey, "ALL")) ? "any" : "all";
            return n == 1
                    ? Strings.text("engine.editor.param-editor.display.condition-list.one", "label", spec.label(),
                            "count", n, "mode", matchMode)
                    : Strings.text("engine.editor.param-editor.display.condition-list.many", "label", spec.label(),
                            "count", n, "mode", matchMode);
        }
        if (spec.type() == ParamType.SOUND) {
            // A whole tune: one note shows its sound, a sequence its length.
            Tune t = TuneActions.fromParams(params);
            if (t.isEmpty()) {
                return Strings.text("engine.editor.param-editor.display.not-set", "label", spec.label());
            }
            if (t.size() == 1) {
                return Strings.text("engine.editor.param-editor.display.sound.one", "label", spec.label(),
                        "sound", SoundPicker.prettyName(t.steps.get(0).sound));
            }
            return Strings.text("engine.editor.param-editor.display.sound.many", "label", spec.label(),
                    "count", t.size());
        }
        String v = raw(spec, params);
        if (v == null) {
            return Strings.text("engine.editor.param-editor.display.not-set", "label", spec.label());
        }
        return switch (spec.type()) {
            case BOOLEAN -> Boolean.parseBoolean(v)
                    ? Strings.text("engine.editor.param-editor.display.boolean.on", "label", spec.label())
                    : Strings.text("engine.editor.param-editor.display.boolean.off", "label", spec.label());
            case MATERIAL -> Strings.text("engine.editor.param-editor.display.material", "label", spec.label(),
                    "material", prettyMaterial(v));
            default -> Strings.text("engine.editor.param-editor.display.default", "label", spec.label(), "value", v);
        };
    }

    private static void openChoice(Player player, String title, List<String> values, String key,
                                   JsonObject params, Runnable reopen) {
        new PickerMenu<>(title, values, 0,
                s -> s, s -> Material.fromKey("minecraft:paper"),
                Strings.text("engine.editor.param-editor.picker.select"),
                Strings.text("engine.editor.param-editor.picker.back"),
                (p, value) -> {
                    params.addProperty(key, value);
                    reopen.run();
                },
                p -> reopen.run()).open(player);
    }

    private static void openIdsOrType(Player player, Engine engine, House house, ParamSpec spec, String key,
                                      JsonObject params, Runnable reopen, List<String> ids, String title) {
        if (ids.isEmpty()) {
            signEdit(player, spec.label(), raw(spec, params), text -> {
                params.addProperty(key, text);
                reopen.run();
            });
            return;
        }
        openChoice(player, title, ids, key, params, reopen);
    }

    private static void signEdit(Player player, String label, String current, java.util.function.Consumer<String> onText) {
        String[] lines = { current == null ? "" : current, SignUX.UNDERLINE, label, "" };
        SignUX.display(player, lines, inputs -> onText.accept(inputs[0].trim()));
    }

    private static String prettyMaterial(String keyString) {
        String name = keyString.contains(":") ? keyString.substring(keyString.indexOf(':') + 1) : keyString;
        return name.replace('_', ' ');
    }
}
