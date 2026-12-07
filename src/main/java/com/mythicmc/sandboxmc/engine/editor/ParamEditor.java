package com.mythicmc.sandboxmc.engine.editor;

import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mythicmc.sandboxmc.chat.ChatInput;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.ConditionInstance;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.engine.MatchMode;
import com.mythicmc.sandboxmc.engine.NestedList;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.engine.ParamType;
import com.mythicmc.sandboxmc.engine.expr.ExprEval;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.menu.MaterialPickerMenu;
import com.mythicmc.sandboxmc.particle.ParticleChooser;
import com.mythicmc.sandboxmc.particle.ParticleSpec;
import com.mythicmc.sandboxmc.particle.ParticleSpecActions;
import com.mythicmc.sandboxmc.particle.ParticleTypePicker;
import com.mythicmc.sandboxmc.sound.SoundPicker;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.sound.Tune;
import com.mythicmc.sandboxmc.sound.TuneActions;
import com.mythicmc.sandboxmc.sound.TuneChooser;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;

/** Values are stored as plain JSON primitives keyed by ParamSpec.key(); a list's match mode sits at key + "_match". */
public final class ParamEditor {

    private ParamEditor() {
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
            case TEXT, EXPRESSION -> ChatInput.open(player, text(spec.type() == ParamType.TEXT
                    ? "prompt.text" : "prompt.expression", "label", spec.label()), current, text -> {
                if (text != null) {
                    params.addProperty(key, text);
                    // A syntax error is flagged but stored, so a half-typed formula doesn't lock the builder out.
                    if (spec.type() == ParamType.TEXT || ExprEval.valid(text)) {
                        Sounds.success(player);
                    } else {
                        Sounds.fail(player);
                        Msg.send(player, Msg.FAIL, text("prompt.expression-error"));
                    }
                }
                reopen.run();
            });
            case INT -> signNumber(player, spec, current, params, reopen, Long::parseLong);
            case DOUBLE -> signNumber(player, spec, current, params, reopen, Double::parseDouble);
            case BOOLEAN -> {
                params.addProperty(key, !Boolean.parseBoolean(current));
                Sounds.click(player);
                reopen.run();
            }
            case MATERIAL -> new MaterialPickerMenu(0, "", (p, mat) -> {
                params.addProperty(key, mat.key().asString());
                Sounds.success(p);
                reopen.run();
            }, p -> reopen.run()).open(player);
            case ENUM -> choose(player, text("picker.choose", "label", spec.label()), spec.enumValues(), key, params,
                    reopen);
            case DIALOGUE, FUNCTION, GUI, CINEMATIC -> {
                Collection<String> ids = switch (spec.type()) {
                    case DIALOGUE -> engine.dialogue().ids(house);
                    case FUNCTION -> engine.functions().names(house);
                    case GUI -> engine.gui().ids(house);
                    default -> engine.cinematics().names(house);
                };
                if (ids.isEmpty()) {
                    signEdit(player, spec.label(), current, text -> {
                        params.addProperty(key, text);
                        reopen.run();
                    });
                } else {
                    choose(player, text("picker." + spec.type().name().toLowerCase(Locale.ROOT)),
                            new ArrayList<>(ids), key, params, reopen);
                }
            }
            // PARTICLE and SOUND own several fields of params (a whole effect, a whole tune), not one key.
            case PARTICLE -> ParticleChooser.open(player, house, ParticleSpecActions.fromParams(params), chosen -> {
                ParticleSpecActions.writeParams(params, chosen);
                Sounds.success(player);
                reopen.run();
            }, p -> reopen.run());
            case SOUND -> TuneChooser.open(player, house, TuneActions.fromParams(params), chosen -> {
                TuneActions.writeParams(params, chosen);
                Sounds.success(player);
                reopen.run();
            }, p -> reopen.run());
            case ACTION_LIST -> {
                List<ActionInstance> nested = NestedList.readActions(params, key);
                Runnable writeBack = () -> {
                    NestedList.writeActions(params, key, nested);
                    flush.run();
                };
                new ActionListEditor(engine, house, spec.label(), nested, 0,
                        p -> { writeBack.run(); reopen.run(); }, writeBack).open(player);
            }
            case CONDITION_LIST -> {
                List<ConditionInstance> nested = NestedList.readConditions(params, key);
                Runnable writeBack = () -> {
                    NestedList.writeConditions(params, key, nested);
                    flush.run();
                };
                new ConditionListEditor(engine, house, spec.label(), nested, () -> matchMode(params, key),
                        m -> params.addProperty(key + "_match", m.name()), 0,
                        p -> { writeBack.run(); reopen.run(); }, writeBack).open(player);
            }
        }
    }

    /** The stored primitive as a string, or null when it is missing or not a primitive (a nested list's array). */
    private static String string(JsonObject params, String key) {
        return params != null && params.get(key) instanceof JsonPrimitive p ? p.getAsString() : null;
    }

    private static MatchMode matchMode(JsonObject params, String key) {
        return MatchMode.of(string(params, key + "_match"));
    }

    public static String raw(ParamSpec spec, JsonObject params) {
        String value = string(params, spec.key());
        if (value != null) {
            return value;
        }
        return spec.def() == null || spec.def().isEmpty() ? null : spec.def();
    }

    public static String display(ParamSpec spec, JsonObject params) {
        String label = spec.label();
        return switch (spec.type()) {
            case PARTICLE -> {
                ParticleSpec s = ParticleSpecActions.fromParams(params);
                yield text("display.particle", "label", label, "shape",
                        s.shapeEnum().displayName().toLowerCase(Locale.ROOT),
                        "particle", ParticleTypePicker.prettyName(s.particle));
            }
            case ACTION_LIST -> {
                int n = NestedList.readActions(params, spec.key()).size();
                yield text(n == 1 ? "display.action-list.one" : "display.action-list.many", "label", label, "count", n);
            }
            case CONDITION_LIST -> {
                int n = NestedList.readConditions(params, spec.key()).size();
                yield text(n == 1 ? "display.condition-list.one" : "display.condition-list.many", "label", label,
                        "count", n, "mode", matchMode(params, spec.key()) == MatchMode.ANY ? "any" : "all");
            }
            case SOUND -> {
                // One note shows its sound, a sequence its length.
                Tune t = TuneActions.fromParams(params);
                yield t.isEmpty() ? text("display.not-set", "label", label)
                        : t.size() == 1 ? text("display.sound.one", "label", label,
                                "sound", SoundPicker.prettyName(t.steps.get(0).sound))
                        : text("display.sound.many", "label", label, "count", t.size());
            }
            default -> {
                String v = raw(spec, params);
                yield v == null ? text("display.not-set", "label", label) : switch (spec.type()) {
                    case BOOLEAN -> text(Boolean.parseBoolean(v) ? "display.boolean.on" : "display.boolean.off",
                            "label", label);
                    case MATERIAL -> text("display.material", "label", label, "material", prettyMaterial(v));
                    default -> text("display.default", "label", label, "value", v);
                };
            }
        };
    }

    static String prettyMaterial(String key) {
        return key.substring(key.indexOf(':') + 1).replace('_', ' ');
    }

    private static String text(String key, Object... fills) {
        return Strings.text("engine.editor.param-editor." + key, fills);
    }

    private static void choose(Player player, String title, List<String> values, String key, JsonObject params,
                               Runnable reopen) {
        new PickerMenu<>(title, values, 0, s -> s, s -> Material.PAPER,
                text("picker.select"), text("picker.back"),
                (p, value) -> {
                    params.addProperty(key, value);
                    reopen.run();
                },
                p -> reopen.run()).open(player);
    }

    private static void signNumber(Player player, ParamSpec spec, String current, JsonObject params, Runnable reopen,
                                   Function<String, Number> parse) {
        signEdit(player, spec.label(), current, text -> {
            try {
                params.addProperty(spec.key(), parse.apply(text.trim()));
                Sounds.success(player);
            } catch (NumberFormatException e) {
                Sounds.fail(player);
            }
            reopen.run();
        });
    }

    private static void signEdit(Player player, String label, String current, Consumer<String> onText) {
        String[] lines = { current == null ? "" : current, SignUX.UNDERLINE, label, "" };
        SignUX.display(player, lines, inputs -> onText.accept(inputs[0].trim()));
    }
}
