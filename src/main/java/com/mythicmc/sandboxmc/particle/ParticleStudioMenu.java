package com.mythicmc.sandboxmc.particle;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.menu.CloseButton;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.preset.PresetLibrary;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;
import net.minestom.server.timer.Task;
import net.minestom.server.timer.TaskSchedule;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * The Particle Studio: a compact composer that edits one live {@link ParticleSpec} in place; every control mutates it and re-opens the studio.
 * The entry point picks the mode: {@link #openForAmbient(Player)} hands out the {@link AmbientTool}; {@link #openNewPreset} and
 * {@link #openEditPreset} save a one-action particle preset; {@link #openForChooser} hands the spec back to a caller.
 */
public final class ParticleStudioMenu extends ChestMenu {

    private static final int PREVIEW_EMISSIONS = 30;
    private static final int MAX_INTERVAL = 500;

    private static final String C_PARTICLE = "#FF8A3D";
    private static final String C_SHAPE = "#B06BFF";
    private static final String C_COUNT = "#5AD6F0";
    private static final String C_SCALE = "#9BE86B";
    private static final String C_SPEED = "#F57AB0";
    private static final String C_RADIUS = "#54E0C8";
    private static final String C_INTERVAL = "#9FB4FF";
    private static final String C_PREVIEW = "#FCCA56";
    private static final String C_APPLY = "#2EE6A0";

    /**
     * What Apply does: AMBIENT hands out the placement tool, PRESET saves a one-action preset to a library, CHOOSE
     * hands the spec back to a caller.
     */
    private enum Target { AMBIENT, PRESET, CHOOSE }

    private final ParticleSpec spec;
    private final Target target;
    private final PresetLibrary presetLibrary;
    private final String presetName;           // PRESET mode: existing preset to overwrite, or null = new
    private final Consumer<Player> presetBack;
    private final int ambientInterval;          // AMBIENT mode: seconds between shows, 0 = constant
    private final Consumer<ParticleSpec> onChosen;

    public static void openForAmbient(Player player) {
        if (SandboxServices.editableHouse(player, Capability.DECOR) == null) {
            Sounds.fail(player);
            return;
        }
        new ParticleStudioMenu(ParticleCatalog.spec(ParticleCatalog.DEFAULT_ID), Target.AMBIENT).display(player);
    }

    public static void openNewPreset(Player player, PresetLibrary library, Consumer<Player> back) {
        new ParticleStudioMenu(new ParticleSpec(), Target.PRESET, library, null, back, 0, null).display(player);
    }

    public static void openEditPreset(Player player, PresetLibrary library, String name, Consumer<Player> back) {
        List<ActionInstance> body = library.get(name);
        ParticleSpec spec = (body != null && !body.isEmpty())
                ? ParticleSpecActions.fromAction(body.get(0)) : new ParticleSpec();
        new ParticleStudioMenu(spec, Target.PRESET, library, name, back, 0, null).display(player);
    }

    /**
     * Compose on the fly for a caller: {@code seed} is copied as the start, Apply hands the spec to {@code onChosen}.
     * Also offers Save as a reusable preset.
     */
    public static void openForChooser(Player player, ParticleSpec seed,
                                      Consumer<ParticleSpec> onChosen, Consumer<Player> back) {
        ParticleSpec start = seed == null ? new ParticleSpec() : seed.copy();
        new ParticleStudioMenu(start, Target.CHOOSE, null, null, back, 0, onChosen).display(player);
    }

    private ParticleStudioMenu(ParticleSpec spec, Target target) {
        this(spec, target, null, null, null, 0, null);
    }

    private ParticleStudioMenu(ParticleSpec spec, Target target, PresetLibrary presetLibrary,
                               String presetName, Consumer<Player> presetBack, int ambientInterval,
                               Consumer<ParticleSpec> onChosen) {
        super(Strings.text("particle.particle-studio-menu.title"), ChestSize.FIVE);
        this.spec = spec;
        this.target = target;
        this.presetLibrary = presetLibrary;
        this.presetName = presetName;
        this.presetBack = presetBack;
        this.ambientInterval = ambientInterval;
        this.onChosen = onChosen;
    }

    private void reopen(Player player) {
        new ParticleStudioMenu(spec, target, presetLibrary, presetName, presetBack, ambientInterval, onChosen)
                .display(player);
    }

    @Override
    protected void registerButtons() {
        // The colour tile shows only for a colourable (dust) particle, so the row reflows.
        List<ClickTile> controls = new ArrayList<>();
        controls.add(new ClickTile(particleButton(), this::pickParticle));
        controls.add(new ClickTile(shapeButton(), this::pickShape));
        if (spec.colorable()) {
            controls.add(new ClickTile(colourButton(), this::editColour));
        }
        controls.add(new ClickTile(countButton(), this::editCount));
        controls.add(new ClickTile(scaleButton(), this::editScale));
        controls.add(new ClickTile(speedButton(), this::editSpeed));
        controls.add(new ClickTile(radiusButton(), this::editRadius));
        if (target == Target.AMBIENT) {
            controls.add(new ClickTile(intervalButton(), this::editInterval));
        }

        int[] slots = contentSlots();
        for (int i = 0; i < controls.size() && i < slots.length; i++) {
            reg(slots[i], controls.get(i));
        }

        reg(38, new ClickTile(previewButton(), this::preview));
        reg(42, new ClickTile(applyButton(), this::apply));
        // Save is offered where Apply does not already save (PRESET mode's Apply does).
        if (target == Target.CHOOSE || target == Target.AMBIENT) {
            reg(43, new ClickTile(saveButton(), this::saveToLibrary));
        }

        String backLabel = switch (target) {
            case PRESET -> Strings.text("particle.particle-studio-menu.title");
            case AMBIENT -> Strings.text("particle.particle-studio-menu.back-label.ambient");
            case CHOOSE -> Strings.text("particle.particle-studio-menu.back-label.choose");
        };
        reg(size.bottomCenter() - 1, ClickTile.back(backLabel, this::back));
        reg(size.bottomCenter(), new CloseButton());
    }

    private int[] contentSlots() {
        int[] slots = new int[14];
        int k = 0;
        for (int row = 1; row <= 2; row++) {
            for (int col = 1; col <= 7; col++) {
                slots[k++] = row * 9 + col;
            }
        }
        return slots;
    }

    private ItemStack particleButton() {
        Lore lore = new Lore();
        lore.wrap(Strings.text("particle.particle-studio-menu.particle-button.lore"));
        lore.addEmpty();
        lore.add(Strings.text("particle.particle-studio-menu.particle-button.now",
                "particle", ParticleTypePicker.prettyName(spec.particle)));
        lore.addEmpty();
        lore.add(Strings.text("particle.particle-studio-menu.particle-button.cta"));
        return MenuStack.of(ParticleIcons.iconFor(spec.particle),
                MiniText.mm("<" + C_PARTICLE + ">" + Strings.text("particle.particle-studio-menu.particle-button.name")), lore);
    }

    private ItemStack shapeButton() {
        ParticleShape shape = spec.shapeEnum();
        Lore lore = new Lore();
        lore.wrap(Strings.text("particle.particle-studio-menu.shape-button.lore"));
        lore.addEmpty();
        lore.add(Strings.text("particle.particle-studio-menu.shape-button.now", "shape", shape.displayName()));
        lore.wrap(Strings.text("particle.particle-studio-menu.shape-button.description", "description", shape.description()));
        lore.addEmpty();
        lore.add(Strings.text("particle.particle-studio-menu.shape-button.cta"));
        return MenuStack.of(shape.icon(), MiniText.mm("<" + C_SHAPE + ">" + Strings.text("particle.particle-studio-menu.shape-button.name")), lore);
    }

    private ItemStack colourButton() {
        String hex = hex(spec.color);
        Lore lore = new Lore();
        lore.wrap(Strings.text("particle.particle-studio-menu.colour-button.lore"));
        lore.addEmpty();
        lore.add(Strings.text("particle.particle-studio-menu.colour-button.now", "hex", hex));
        lore.addEmpty();
        lore.add(Strings.text("particle.particle-studio-menu.colour-button.cta"));
        return MenuStack.of(Material.WHITE_DYE, MiniText.mm("<" + hex + ">" + Strings.text("particle.particle-studio-menu.colour-button.name")), lore);
    }

    private ItemStack countButton() {
        Lore lore = new Lore();
        lore.wrap(Strings.text("particle.particle-studio-menu.count-button.lore"));
        lore.addEmpty();
        lore.add(Strings.text("particle.particle-studio-menu.count-button.now", "count", spec.count));
        lore.addEmpty();
        lore.add(Strings.text("particle.particle-studio-menu.count-button.cta"));
        return MenuStack.of(Material.GUNPOWDER, MiniText.mm("<" + C_COUNT + ">" + Strings.text("particle.particle-studio-menu.count-button.name")), lore);
    }

    private ItemStack scaleButton() {
        Lore lore = new Lore();
        lore.wrap(Strings.text("particle.particle-studio-menu.scale-button.lore"));
        lore.addEmpty();
        lore.add(Strings.text("particle.particle-studio-menu.scale-button.now", "scale", trim(spec.scale)));
        lore.addEmpty();
        lore.add(Strings.text("particle.particle-studio-menu.scale-button.cta"));
        return MenuStack.of(Material.SLIME_BALL, MiniText.mm("<" + C_SCALE + ">" + Strings.text("particle.particle-studio-menu.scale-button.name")), lore);
    }

    private ItemStack speedButton() {
        Lore lore = new Lore();
        lore.wrap(Strings.text("particle.particle-studio-menu.speed-button.lore"));
        lore.addEmpty();
        lore.add(Strings.text("particle.particle-studio-menu.speed-button.now", "speed", trim(spec.speed)));
        lore.addEmpty();
        lore.add(Strings.text("particle.particle-studio-menu.speed-button.cta"));
        return MenuStack.of(Material.FEATHER, MiniText.mm("<" + C_SPEED + ">" + Strings.text("particle.particle-studio-menu.speed-button.name")), lore);
    }

    private ItemStack radiusButton() {
        Lore lore = new Lore();
        lore.wrap(Strings.text("particle.particle-studio-menu.radius-button.lore"));
        lore.addEmpty();
        lore.add(Strings.text("particle.particle-studio-menu.radius-button.now", "radius", trim(spec.radius)));
        lore.addEmpty();
        lore.add(Strings.text("particle.particle-studio-menu.radius-button.cta"));
        return MenuStack.of(Material.END_CRYSTAL, MiniText.mm("<" + C_RADIUS + ">" + Strings.text("particle.particle-studio-menu.radius-button.name")), lore);
    }

    private ItemStack intervalButton() {
        Lore lore = new Lore();
        lore.wrap(Strings.text("particle.particle-studio-menu.interval-button.lore"));
        lore.addEmpty();
        lore.add(Strings.text("particle.particle-studio-menu.interval-button.now", "interval", intervalText(ambientInterval)));
        lore.addEmpty();
        lore.add(Strings.text("particle.particle-studio-menu.interval-button.cta"));
        return MenuStack.of(Material.CLOCK, MiniText.mm("<" + C_INTERVAL + ">" + Strings.text("particle.particle-studio-menu.interval-button.name")), lore);
    }

    private ItemStack previewButton() {
        Lore lore = new Lore();
        lore.wrap(Strings.text("particle.particle-studio-menu.preview-button.lore"));
        lore.addEmpty();
        lore.add(Strings.text("particle.particle-studio-menu.preview-button.cta"));
        return MenuStack.of(Material.SPYGLASS, MiniText.mm("<" + C_PREVIEW + ">" + Strings.text("particle.particle-studio-menu.preview-button.name")), lore);
    }

    private ItemStack applyButton() {
        String label = switch (target) {
            case AMBIENT -> Strings.text("particle.particle-studio-menu.apply-button.label.ambient");
            case PRESET -> presetName == null
                    ? Strings.text("particle.particle-studio-menu.apply-button.label.preset-new")
                    : Strings.text("particle.particle-studio-menu.apply-button.label.preset-existing");
            case CHOOSE -> Strings.text("particle.particle-studio-menu.apply-button.label.choose");
        };
        String desc = switch (target) {
            case AMBIENT -> Strings.text("particle.particle-studio-menu.apply-button.desc.ambient");
            case PRESET -> Strings.text("particle.particle-studio-menu.apply-button.desc.preset");
            case CHOOSE -> Strings.text("particle.particle-studio-menu.apply-button.desc.choose");
        };
        String cta = switch (target) {
            case AMBIENT -> Strings.text("particle.particle-studio-menu.apply-button.cta.ambient");
            case CHOOSE -> Strings.text("particle.particle-studio-menu.apply-button.cta.choose");
            case PRESET -> Strings.text("particle.particle-studio-menu.apply-button.cta.preset");
        };
        Lore lore = new Lore();
        lore.wrap("<gray>" + desc);
        lore.addEmpty();
        lore.add("<cta>" + cta);
        Material icon = target == Target.AMBIENT ? Material.BLAZE_ROD : Material.NETHER_STAR;
        return MenuStack.of(icon, MiniText.mm("<" + C_APPLY + ">" + label), lore);
    }

    private ItemStack saveButton() {
        Lore lore = new Lore();
        lore.wrap(Strings.text("particle.particle-studio-menu.save-button.lore"));
        lore.addEmpty();
        lore.add(Strings.text("particle.particle-studio-menu.save-button.cta"));
        return MenuStack.of(Material.BOOK, MiniText.mm("<#F0B23D>" + Strings.text("particle.particle-studio-menu.save-button.name")), lore);
    }

    private void pickParticle(Player player) {
        new ParticleTypePicker(spec, this::reopen).display(player);
    }

    private void pickShape(Player player) {
        new ShapePicker(spec, this::reopen).display(player);
    }

    private void editColour(Player player) {
        SignUX.display(player, SignUX.inputLines(Strings.text("particle.particle-studio-menu.edit-colour.prompt"),
                Strings.text("particle.particle-studio-menu.edit-number.now", "current", hex(spec.color))), inputs -> {
            String t = inputs[0] == null ? "" : inputs[0].trim();
            if (t.startsWith("#")) {
                t = t.substring(1);
            }
            try {
                if (t.length() != 6) {
                    throw new NumberFormatException("need 6 hex digits");
                }
                spec.color = Integer.parseInt(t, 16) & 0xFFFFFF;
                spec.colored = true;
                success(player);
            } catch (NumberFormatException e) {
                fail(player);
            }
            reopen(player);
        });
    }

    private void editCount(Player player) {
        editNumber(player, Strings.text("particle.particle-studio-menu.edit-count.prompt"), String.valueOf(spec.count), text -> {
            try {
                int v = Integer.parseInt(text.trim());
                if (v < 1 || v > 200) {
                    throw new NumberFormatException("out of range");
                }
                spec.count = v;
                success(player);
            } catch (NumberFormatException e) {
                fail(player);
            }
        });
    }

    private void editScale(Player player) {
        editNumber(player, Strings.text("particle.particle-studio-menu.edit-scale.prompt"), trim(spec.scale), text -> {
            try {
                float v = Float.parseFloat(text.trim());
                if (v <= 0f || v > 5f) {
                    throw new NumberFormatException("out of range");
                }
                spec.scale = v;
                success(player);
            } catch (NumberFormatException e) {
                fail(player);
            }
        });
    }

    private void editSpeed(Player player) {
        editNumber(player, Strings.text("particle.particle-studio-menu.edit-speed.prompt"), trim(spec.speed), text -> {
            try {
                double v = Double.parseDouble(text.trim());
                if (v < 0 || v > 2) {
                    throw new NumberFormatException("out of range");
                }
                spec.speed = v;
                success(player);
            } catch (NumberFormatException e) {
                fail(player);
            }
        });
    }

    private void editRadius(Player player) {
        editNumber(player, Strings.text("particle.particle-studio-menu.edit-radius.prompt"), trim(spec.radius), text -> {
            try {
                double v = Double.parseDouble(text.trim());
                if (v <= 0 || v > 5) {
                    throw new NumberFormatException("out of range");
                }
                spec.radius = v;
                success(player);
            } catch (NumberFormatException e) {
                fail(player);
            }
        });
    }

    private void editInterval(Player player) {
        SignUX.display(player, SignUX.inputLines(Strings.text("particle.particle-studio-menu.edit-interval.prompt"),
                Strings.text("particle.particle-studio-menu.edit-number.now", "current", intervalText(ambientInterval))), inputs -> {
            int next = ambientInterval;
            try {
                int v = Integer.parseInt(inputs[0] == null ? "" : inputs[0].trim());
                if (v < 0 || v > MAX_INTERVAL) {
                    throw new NumberFormatException("out of range");
                }
                next = v;
                success(player);
            } catch (NumberFormatException e) {
                fail(player);
            }
            new ParticleStudioMenu(spec, target, presetLibrary, presetName, presetBack, next, onChosen).display(player);
        });
    }

    private void editNumber(Player player, String label, String current, Consumer<String> set) {
        SignUX.display(player, SignUX.inputLines(label,
                Strings.text("particle.particle-studio-menu.edit-number.now", "current", current)), inputs -> {
            set.accept(inputs[0] == null ? "" : inputs[0]);
            reopen(player);
        });
    }

    private void preview(Player player) {
        // Snapshot so an edit after closing can't change a running preview; close so the particles don't render behind
        // the inventory.
        ParticleSpec snapshot = spec.copy();
        player.closeInventory();
        Task[] holder = new Task[1];
        int[] counter = {0};
        holder[0] = MinecraftServer.getSchedulerManager().buildTask(() -> {
            if (!player.isOnline() || player.getInstance() == null) {
                holder[0].cancel();
                return;
            }
            if (counter[0] >= PREVIEW_EMISSIONS) {
                holder[0].cancel();
                reopen(player);
                return;
            }
            ParticleEmitter.emit(List.of(player), player.getPosition(), snapshot, counter[0]);
            counter[0]++;
        }).repeat(TaskSchedule.tick(2)).schedule();
    }

    private void apply(Player player) {
        switch (target) {
            case AMBIENT -> {
                player.getInventory().addItemStack(AmbientTool.toolFor(spec.copy(), ambientInterval));
                player.closeInventory();
                BuildPlayer bp = BuildPlayer.of(player);
                bp.playSound(SoundEvent.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, Pitch.base(1.0).addRand(0.1));
                bp.sendPit(NamedTextColor.GREEN, Strings.text("particle.particle-studio-menu.apply.tool-title"),
                        MiniText.mm(Strings.text("particle.particle-studio-menu.apply.tool-message",
                                "shape", spec.shapeEnum().displayName().toLowerCase(Locale.ROOT),
                                "particle", ParticleTypePicker.prettyName(spec.particle),
                                "interval", intervalText(ambientInterval))));
            }
            case PRESET -> savePreset(player);
            case CHOOSE -> {
                // The caller writes the spec onto the action's params and re-opens the param screen, which replaces
                // this one; no closeInventory.
                success(player);
                if (onChosen != null) {
                    onChosen.accept(spec.copy());
                }
            }
        }
    }

    /**
     * Saves the composed effect as a particle preset in the primary library (house if they manage this sandbox, else
     * personal), prompting for a name.
     */
    private void saveToLibrary(Player player) {
        House house = SandboxServices.editableHouse(player, Capability.SCRIPTING);
        List<PresetLibrary> libraries = SandboxServices.presets().librariesFor(player, house);
        if (libraries.isEmpty()) {
            fail(player);
            reopen(player);
            return;
        }
        PresetLibrary library = libraries.get(0);
        SignUX.display(player, SignUX.inputLines(Strings.text("particle.particle-studio-menu.save-to-library.prompt")), inputs -> {
            String trimmed = inputs[0].trim();
            if (trimmed.isEmpty()) {
                fail(player);
                reopen(player);
                return;
            }
            if (library.exists(trimmed)) {
                fail(player);
                BuildPlayer.of(player).sendPit(NamedTextColor.RED, Strings.text("particle.particle-studio-menu.exists-title"),
                        MiniText.mm(Strings.text("particle.particle-studio-menu.save-to-library.exists-message", "name", trimmed)));
                reopen(player);
                return;
            }
            List<ActionInstance> body = library.create(trimmed);
            if (body == null) {
                fail(player);
                reopen(player);
                return;
            }
            body.add(ParticleSpecActions.toAction(spec.copy()));
            library.save();
            saved(player, MiniText.mm(Strings.text("particle.particle-studio-menu.save-to-library.saved-message",
                    "name", trimmed, "library", library.label())));
            reopen(player);
        });
    }

    private void savePreset(Player player) {
        if (presetName != null) {
            List<ActionInstance> body = presetLibrary.get(presetName);
            if (body != null) {
                body.clear();
                body.add(ParticleSpecActions.toAction(spec.copy()));
                presetLibrary.save();
            }
            saved(player, MiniText.mm(Strings.text("particle.particle-studio-menu.save-preset.saved-message", "name", presetName)));
            presetBack.accept(player);
            return;
        }
        SignUX.display(player, SignUX.inputLines(Strings.text("particle.particle-studio-menu.save-preset.prompt")), inputs -> {
            String trimmed = inputs[0].trim();
            if (trimmed.isEmpty()) {
                fail(player);
                reopen(player);
                return;
            }
            if (presetLibrary.exists(trimmed)) {
                fail(player);
                BuildPlayer.of(player).sendPit(NamedTextColor.RED, Strings.text("particle.particle-studio-menu.exists-title"),
                        MiniText.mm(Strings.text("particle.particle-studio-menu.save-preset.exists-message", "name", trimmed)));
                reopen(player);
                return;
            }
            List<ActionInstance> body = presetLibrary.create(trimmed);
            body.add(ParticleSpecActions.toAction(spec.copy()));
            presetLibrary.save();
            saved(player, MiniText.mm(Strings.text("particle.particle-studio-menu.save-preset.saved-message", "name", trimmed)));
            presetBack.accept(player);
        });
    }

    private void back(Player player) {
        if (target == Target.PRESET || target == Target.CHOOSE) {
            presetBack.accept(player);
        } else {
            ParticlesMenu.openFor(player);
        }
    }

    private static void success(Player player) {
        Sounds.success(player);
    }

    private static void fail(Player player) {
        Sounds.fail(player);
    }

    private static void saved(Player player, net.kyori.adventure.text.Component message) {
        BuildPlayer bp = BuildPlayer.of(player);
        bp.playSound(SoundEvent.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, Pitch.base(1.0).addRand(0.1));
        bp.sendPit(NamedTextColor.GREEN, Strings.text("particle.particle-studio-menu.saved-title"), message);
    }

    private static String hex(int rgb) {
        return String.format("#%06X", rgb & 0xFFFFFF);
    }

    private static String intervalText(int seconds) {
        return seconds <= 0 ? Strings.text("particle.particle-studio-menu.interval-text.constant")
                : Strings.text("particle.particle-studio-menu.interval-text.every", "seconds", seconds);
    }

    private static String trim(double value) {
        if (value == Math.rint(value) && !Double.isInfinite(value)) {
            return String.valueOf((long) value);
        }
        return String.valueOf(Math.round(value * 100.0) / 100.0);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
