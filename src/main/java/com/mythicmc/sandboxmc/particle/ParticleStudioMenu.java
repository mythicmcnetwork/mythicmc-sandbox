package com.mythicmc.sandboxmc.particle;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.build.menu.CloseButton;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.preset.PresetLibrary;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoublePredicate;

/** The Particle Studio: edits one live {@link ParticleSpec} in place; every control mutates it and re-opens. */
public final class ParticleStudioMenu extends ChestMenu {

    private static final String K = "particle.particle-studio-menu.";
    private static final int MAX_INTERVAL = 500;
    private static final int[] CONTROL_SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25};

    /** What Apply does. */
    private sealed interface Target {
        /** Hands out the placement tool; {@code interval} is seconds between shows, 0 constant. */
        record Ambient(int interval) implements Target {
        }

        /** Saves a one-action preset; {@code name} is the preset to overwrite, null for a new one. */
        record Preset(PresetLibrary library, String name, Consumer<Player> back) implements Target {
        }

        /** Hands the spec back to a caller. */
        record Choose(Consumer<ParticleSpec> onChosen, Consumer<Player> back) implements Target {
        }
    }

    private final ParticleSpec spec;
    private final Target target;

    private ParticleStudioMenu(ParticleSpec spec, Target target) {
        super(Strings.text(K + "title"), ChestSize.FIVE);
        this.spec = spec;
        this.target = target;
    }

    public static void openForAmbient(Player player) {
        if (SandboxServices.editableHouse(player, Capability.DECOR) == null) {
            Sounds.fail(player);
            return;
        }
        new ParticleStudioMenu(ParticleCatalog.spec(ParticleCatalog.DEFAULT_ID), new Target.Ambient(0)).display(player);
    }

    public static void openNewPreset(Player player, PresetLibrary library, Consumer<Player> back) {
        new ParticleStudioMenu(new ParticleSpec(), new Target.Preset(library, null, back)).display(player);
    }

    public static void openEditPreset(Player player, PresetLibrary library, String name, Consumer<Player> back) {
        new ParticleStudioMenu(ParticlePresetsMenu.specOf(library, name), new Target.Preset(library, name, back)).display(player);
    }

    /** {@code seed} is copied as the start; Apply hands the spec to {@code onChosen}. */
    public static void openForChooser(Player player, ParticleSpec seed, Consumer<ParticleSpec> onChosen, Consumer<Player> back) {
        new ParticleStudioMenu(seed == null ? new ParticleSpec() : seed.copy(), new Target.Choose(onChosen, back)).display(player);
    }

    private void reopen(Player player) {
        new ParticleStudioMenu(spec, target).display(player);
    }

    @Override
    protected void registerButtons() {
        List<ClickTile> controls = new ArrayList<>();
        controls.add(tile("particle", ParticleIcons.iconFor(spec.particle), "#FF8A3D",
                lore -> now(lore, "particle", "particle", ParticleTypePicker.prettyName(spec.particle)),
                p -> new ParticleTypePicker(spec, this::reopen).display(p)));
        controls.add(tile("shape", spec.shapeEnum().icon(), "#B06BFF", lore -> {
            now(lore, "shape", "shape", spec.shapeEnum().displayName());
            lore.wrap(Strings.text(K + "shape-button.description", "description", spec.shapeEnum().description()));
        }, p -> new ShapePicker(spec, this::reopen).display(p)));
        // Only a colourable (dust) particle shows the colour tile, so the row reflows.
        if (spec.colorable()) {
            controls.add(tile("colour", Material.WHITE_DYE, hex(spec.color),
                    lore -> now(lore, "colour", "hex", hex(spec.color)), this::editColour));
        }
        controls.add(numberTile("count", Material.GUNPOWDER, "#5AD6F0", spec.count, true,
                v -> v >= 1 && v <= ParticleSpec.MAX_COUNT, v -> spec.count = (int) v));
        controls.add(numberTile("scale", Material.SLIME_BALL, "#9BE86B", spec.scale, false,
                v -> v > 0 && v <= ParticleSpec.MAX_SCALE, v -> spec.scale = (float) v));
        controls.add(numberTile("speed", Material.FEATHER, "#F57AB0", spec.speed, false,
                v -> v >= 0 && v <= ParticleSpec.MAX_SPEED, v -> spec.speed = v));
        controls.add(numberTile("radius", Material.END_CRYSTAL, "#54E0C8", spec.radius, false,
                v -> v > 0 && v <= ParticleSpec.MAX_RADIUS, v -> spec.radius = v));
        if (target instanceof Target.Ambient(int interval)) {
            controls.add(tile("interval", Material.CLOCK, "#9FB4FF",
                    lore -> now(lore, "interval", "interval", intervalText(interval)), this::editInterval));
        }
        for (int i = 0; i < controls.size(); i++) {
            reg(CONTROL_SLOTS[i], controls.get(i));
        }

        reg(38, tile("preview", Material.SPYGLASS, "#FCCA56", lore -> { }, p -> ParticleEmitter.preview(p, spec, () -> reopen(p))));
        reg(42, applyTile());
        if (!(target instanceof Target.Preset)) {
            reg(43, tile("save", Material.BOOK, "#F0B23D", lore -> { }, this::saveToLibrary));
        }
        String backLabel = switch (target) {
            case Target.Preset _ -> Strings.text(K + "title");
            case Target.Ambient _ -> Strings.text(K + "back-label.ambient");
            case Target.Choose _ -> Strings.text(K + "back-label.choose");
        };
        reg(size.bottomCenter() - 1, ClickTile.back(backLabel, this::back));
        reg(size.bottomCenter(), new CloseButton());
    }

    /** A control tile: description, whatever {@code body} adds, then the call to action. */
    private static ClickTile tile(String key, Material icon, String color, Consumer<Lore> body, Consumer<Player> click) {
        String k = K + key + "-button.";
        Lore lore = new Lore().wrap(Strings.text(k + "lore")).addEmpty();
        body.accept(lore);
        if (!lore.lines().getLast().equals(Component.empty())) {
            lore.addEmpty();
        }
        lore.add(Strings.text(k + "cta"));
        return new ClickTile(MenuStack.of(icon, MiniText.mm("<" + color + ">" + Strings.text(k + "name")), lore), click);
    }

    private static void now(Lore lore, String key, String token, Object value) {
        lore.add(Strings.text(K + key + "-button.now", token, value));
    }

    private ClickTile numberTile(String key, Material icon, String color, double current, boolean integer,
                                 DoublePredicate valid, DoubleConsumer set) {
        String shown = trim(current);
        return tile(key, icon, color, lore -> now(lore, key, key, shown),
                player -> prompt(player, Strings.text(K + "edit-" + key + ".prompt"), shown, text -> {
                    try {
                        double v = integer ? Integer.parseInt(text) : Double.parseDouble(text);
                        if (!valid.test(v)) {
                            throw new NumberFormatException(key + " out of range: " + v);
                        }
                        set.accept(v);
                        Sounds.success(player);
                    } catch (NumberFormatException e) {
                        Sounds.fail(player);
                    }
                    reopen(player);
                }));
    }

    private ClickTile applyTile() {
        String mode = switch (target) {
            case Target.Ambient _ -> "ambient";
            case Target.Preset _ -> "preset";
            case Target.Choose _ -> "choose";
        };
        String label = target instanceof Target.Preset preset ? (preset.name() == null ? "preset-new" : "preset-existing") : mode;
        Lore lore = new Lore().wrap("<gray>" + Strings.text(K + "apply-button.desc." + mode)).addEmpty()
                .add("<cta>" + Strings.text(K + "apply-button.cta." + mode));
        Material icon = target instanceof Target.Ambient ? Material.BLAZE_ROD : Material.NETHER_STAR;
        return new ClickTile(MenuStack.of(icon, MiniText.mm("<#2EE6A0>" + Strings.text(K + "apply-button.label." + label)), lore),
                this::apply);
    }

    private static void prompt(Player player, String label, String current, Consumer<String> onInput) {
        SignUX.display(player, SignUX.inputLines(label, Strings.text(K + "edit-number.now", "current", current)),
                inputs -> onInput.accept(inputs[0].trim()));
    }

    private void editColour(Player player) {
        prompt(player, Strings.text(K + "edit-colour.prompt"), hex(spec.color), text -> {
            String digits = text.startsWith("#") ? text.substring(1) : text;
            try {
                if (digits.length() != 6) {
                    throw new NumberFormatException("colour needs 6 hex digits: " + digits);
                }
                spec.color = Integer.parseInt(digits, 16) & 0xFFFFFF;
                spec.colored = true;
                Sounds.success(player);
            } catch (NumberFormatException e) {
                Sounds.fail(player);
            }
            reopen(player);
        });
    }

    private void editInterval(Player player) {
        int current = ((Target.Ambient) target).interval();
        prompt(player, Strings.text(K + "edit-interval.prompt"), intervalText(current), text -> {
            int next = current;
            try {
                int v = Integer.parseInt(text);
                if (v < 0 || v > MAX_INTERVAL) {
                    throw new NumberFormatException("interval out of range: " + v);
                }
                next = v;
                Sounds.success(player);
            } catch (NumberFormatException e) {
                Sounds.fail(player);
            }
            new ParticleStudioMenu(spec, new Target.Ambient(next)).display(player);
        });
    }

    private void apply(Player player) {
        switch (target) {
            case Target.Ambient(int interval) -> {
                player.getInventory().addItemStack(AmbientTool.toolFor(spec.copy(), interval));
                player.closeInventory();
                pit(player, NamedTextColor.GREEN, "apply.tool-title", Strings.text(K + "apply.tool-message",
                        "shape", spec.shapeEnum().displayName().toLowerCase(Locale.ROOT),
                        "particle", ParticleTypePicker.prettyName(spec.particle), "interval", intervalText(interval)));
            }
            case Target.Preset(PresetLibrary library, String name, Consumer<Player> back) when name != null -> {
                List<ActionInstance> body = library.get(name);
                if (body != null) {
                    body.clear();
                    body.add(ParticleSpecActions.toAction(spec.copy()));
                    library.save();
                }
                pit(player, NamedTextColor.GREEN, "saved-title", Strings.text(K + "save-preset.saved-message", "name", name));
                back.accept(player);
            }
            case Target.Preset(PresetLibrary library, var _, Consumer<Player> back) ->
                    saveNamed(player, library, "save-preset", back);
            case Target.Choose(Consumer<ParticleSpec> onChosen, var _) -> {
                // The caller re-opens the param screen, which replaces this one.
                Sounds.success(player);
                onChosen.accept(spec.copy());
            }
        }
    }

    /** Saves to the primary library: the house's if they manage this sandbox, else their own. */
    private void saveToLibrary(Player player) {
        List<PresetLibrary> libraries = SandboxServices.presets()
                .librariesFor(player, SandboxServices.editableHouse(player, Capability.SCRIPTING));
        if (libraries.isEmpty()) {
            Sounds.fail(player);
            reopen(player);
            return;
        }
        saveNamed(player, libraries.getFirst(), "save-to-library", this::reopen);
    }

    /** Prompts for a new preset name in {@code library}; {@code keys} picks the copy; {@code after} runs once saved. */
    private void saveNamed(Player player, PresetLibrary library, String keys, Consumer<Player> after) {
        SignUX.display(player, SignUX.inputLines(Strings.text(K + keys + ".prompt")), inputs -> {
            String name = inputs[0].trim();
            boolean taken = library.exists(name);
            List<ActionInstance> body = name.isEmpty() || taken ? null : library.create(name);
            if (body == null) {
                Sounds.fail(player);
                if (taken) {
                    pit(player, NamedTextColor.RED, "exists-title", Strings.text(K + keys + ".exists-message", "name", name));
                }
                reopen(player);
                return;
            }
            body.add(ParticleSpecActions.toAction(spec.copy()));
            library.save();
            pit(player, NamedTextColor.GREEN, "saved-title",
                    Strings.text(K + keys + ".saved-message", "name", name, "library", library.label()));
            after.accept(player);
        });
    }

    private void back(Player player) {
        switch (target) {
            case Target.Ambient _ -> ParticlesMenu.openFor(player);
            case Target.Preset preset -> preset.back().accept(player);
            case Target.Choose choose -> choose.back().accept(player);
        }
    }

    private static void pit(Player player, NamedTextColor color, String titleKey, String messageMM) {
        BuildPlayer bp = BuildPlayer.of(player);
        if (color == NamedTextColor.GREEN) {
            bp.playSound(SoundEvent.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, Pitch.base(1.0).addRand(0.1));
        }
        bp.sendPit(color, Strings.text(K + titleKey), MiniText.mm(messageMM));
    }

    private static String hex(int rgb) {
        return String.format("#%06X", rgb & 0xFFFFFF);
    }

    private static String intervalText(int seconds) {
        return seconds <= 0 ? Strings.text(K + "interval-text.constant")
                : Strings.text(K + "interval-text.every", "seconds", seconds);
    }

    private static String trim(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(Math.round(value * 100.0) / 100.0);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
