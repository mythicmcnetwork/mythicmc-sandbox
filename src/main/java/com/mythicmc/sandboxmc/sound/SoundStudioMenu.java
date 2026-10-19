package com.mythicmc.sandboxmc.sound;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.pagination.MenuPagination;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.preset.PresetLibrary;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The Sound Studio composer: a live editor for one {@link Tune}, as a paginated list of notes; shift-click slides a note earlier or later.
 * The entry point picks the mode: PRESET ({@link #openNewPreset}, {@link #openEditPreset}) saves a one-action {@code play_tune} preset;
 * CHOOSE ({@link #openForChooser}) hands the tune back to a caller without saving.
 */
public final class SoundStudioMenu extends ChestMenu {

    private static final String C_NOTE = "#4FD6E0";
    private static final String C_PREVIEW = "#FCCA56";
    private static final String C_APPLY = "#2EE6A0";
    private static final String C_ADD = "#3DDC84";
    private static final String C_SAVE = "#F0B23D";

    private enum Target { PRESET, CHOOSE }

    private final Tune tune;
    private final Target target;
    private final String presetName;     // PRESET mode: existing tune preset to overwrite, or null = new
    private final PresetLibrary library;
    private final Consumer<Player> back;
    private final Consumer<Tune> onChosen;

    private final MenuPagination pagination = new MenuPagination(this, ChestLayouts.INSIDE);

    public static void openNewPreset(Player player, PresetLibrary library, Consumer<Player> back) {
        new SoundStudioMenu(SoundCatalog.chime(), Target.PRESET, null, library, back, null).display(player);
    }

    public static void openEditPreset(Player player, PresetLibrary library, String name, Consumer<Player> back) {
        List<ActionInstance> body = library.get(name);
        Tune tune = (body != null && !body.isEmpty()) ? TuneActions.fromAction(body.get(0)) : new Tune();
        new SoundStudioMenu(tune, Target.PRESET, name, library, back, null).display(player);
    }

    /**
     * Compose a tune on the fly for a caller; {@code seed} is copied (empty starts from a starter chime), Apply hands
     * the result to {@code onChosen}. Also offers Save as a preset.
     */
    public static void openForChooser(Player player, Tune seed, Consumer<Tune> onChosen, Consumer<Player> back) {
        Tune start = (seed == null || seed.isEmpty()) ? SoundCatalog.chime() : seed.copy();
        new SoundStudioMenu(start, Target.CHOOSE, null, null, back, onChosen).display(player);
    }

    private SoundStudioMenu(Tune tune, Target target, String presetName, PresetLibrary library,
                            Consumer<Player> back, Consumer<Tune> onChosen) {
        super(Strings.text("sound.sound-studio.title"));
        this.tune = tune;
        this.target = target;
        this.presetName = presetName;
        this.library = library;
        this.back = back;
        this.onChosen = onChosen;
        setTitleFunction(player -> pagination.titleWithPages(MiniText.mm(title(player))));
    }

    private String title(Player player) {
        return (target == Target.PRESET && presetName != null)
                ? Strings.text(player, "sound.sound-studio.tune-title", "name", presetName)
                : Strings.text(player, "sound.sound-studio.title");
    }

    @Override
    protected void registerButtons() {
        List<Integer> indices = new ArrayList<>(tune.steps.size());
        for (int i = 0; i < tune.steps.size(); i++) {
            indices.add(i);
        }
        pagination.distribute(indices, (slot, index) -> new NoteButton(index), this::reg);

        // Add-note is a permanent control, not a content tile, so it stays reachable when a page is full.
        reg(size.minus(7), new TunesMenu.ViewerButton(this::addButton, this::addNote));
        reg(size.minus(6), new TunesMenu.ViewerButton(this::previewButton, this::preview));
        reg(size.minus(2), new TunesMenu.ViewerButton(this::applyButton, this::apply));
        if (target == Target.CHOOSE) {
            reg(size.minus(1), new TunesMenu.ViewerButton(this::saveButton, this::saveToLibrary));
        }
        reg(size.bottomCenter() - 1, SoundUi.back("Back", back));
        reg(size.bottomCenter(), SoundUi.close());
    }

    private final class NoteButton implements ChestButton {
        private final int index;

        NoteButton(int index) {
            this.index = index;
        }

        @Override
        public void clickButton(Player player, ButtonClick click) {
            if (click.isSneakClick()) {
                move(player, index, click.isRightClick() ? index + 1 : index - 1);
            } else if (!click.isRightClick()) {
                new TuneNoteMenu(tune, index, SoundStudioMenu.this::reopen).display(player);
            }
        }

        @Override
        public ItemStack renderButton(Player player) {
            TuneStep step = tune.steps.get(index);
            Lore lore = new Lore();
            lore.add("<gray>" + SoundPicker.prettyName(step.sound));
            lore.add(Strings.text(player, "sound.sound-studio.note.volume-delay", "volume", trim(step.volume), "delay", step.delay));
            lore.addEmpty();
            lore.add("<cta>" + Strings.text(player, "sound.sound-studio.note.edit-cta"));
            lore.add("<yellow>" + Strings.text(player, "sound.sound-studio.note.move-cta"));
            return MenuStack.of(SoundIcons.iconFor(step.sound),
                    MiniText.mm("<" + C_NOTE + ">" + Strings.text(player, "sound.sound-studio.note.title",
                            "index", index + 1, "note", Notes.nameFor(step.pitch))), lore);
        }
    }

    private void move(Player player, int from, int to) {
        if (to < 0 || to >= tune.steps.size()) {
            SoundUi.fail(player);
            return;
        }
        TuneStep moved = tune.steps.remove(from);
        tune.steps.add(to, moved);
        SoundUi.confirm(player);
        reopen(player);
    }

    private ItemStack addButton(Player player) {
        Lore lore = new Lore();
        lore.wrap(Strings.text(player, "sound.sound-studio.add.description"));
        lore.addEmpty();
        lore.add("<cta>" + Strings.text(player, "sound.sound-studio.add.cta"));
        return MenuStack.of(Material.NOTE_BLOCK, MiniText.mm("<" + C_ADD + ">" + Strings.text(player, "sound.sound-studio.add.title")), lore);
    }

    private ItemStack previewButton(Player player) {
        Lore lore = new Lore();
        lore.add(Strings.text(player, "sound.sound-studio.preview.description"));
        lore.add(Strings.text(player, "sound.sound-studio.preview.duration", "count", tune.steps.size(), "duration", seconds(tune.durationTicks())));
        lore.addEmpty();
        lore.add("<cta>" + Strings.text(player, "sound.sound-studio.preview.cta"));
        return MenuStack.of(Material.JUKEBOX, MiniText.mm("<" + C_PREVIEW + ">" + Strings.text(player, "sound.sound-studio.preview.title")), lore);
    }

    private ItemStack applyButton(Player player) {
        String label = switch (target) {
            case CHOOSE -> Strings.text(player, "sound.sound-studio.apply.use-title");
            case PRESET -> presetName == null ? Strings.text(player, "sound.sound-studio.apply.save-title") : Strings.text(player, "sound.sound-studio.apply.save-changes-title");
        };
        String desc = switch (target) {
            case CHOOSE -> Strings.text(player, "sound.sound-studio.apply.use-description");
            case PRESET -> Strings.text(player, "sound.sound-studio.apply.save-description");
        };
        Lore lore = new Lore();
        lore.wrap("<gray>" + desc);
        lore.addEmpty();
        lore.add("<cta>" + Strings.text(player, "sound.sound-studio.apply.cta"));
        return MenuStack.of(Material.NETHER_STAR, MiniText.mm("<" + C_APPLY + ">" + label), lore);
    }

    private ItemStack saveButton(Player player) {
        Lore lore = new Lore();
        lore.wrap(Strings.text(player, "sound.sound-studio.save.description"));
        lore.addEmpty();
        lore.add("<cta>" + Strings.text(player, "sound.sound-studio.save.cta"));
        return MenuStack.of(Material.BOOK, MiniText.mm("<" + C_SAVE + ">" + Strings.text(player, "sound.sound-studio.save.title")), lore);
    }

    private void addNote(Player player) {
        SoundUi.confirm(player);
        tune.steps.add(new TuneStep());
        new TuneNoteMenu(tune, tune.steps.size() - 1, this::reopen).display(player);
    }

    private void preview(Player player) {
        if (tune.isEmpty()) {
            SoundUi.fail(player);
            return;
        }
        // Sound plays with the inventory open, unlike the particle preview, so the studio stays up.
        TunePlayer.play(player, tune.copy());
    }

    private void apply(Player player) {
        if (tune.isEmpty()) {
            SoundUi.fail(player);
            SoundUi.pitError(player, Strings.text(player, "sound.sound-studio.error.empty"));
            return;
        }
        switch (target) {
            case CHOOSE -> {
                // The caller writes the tune onto the action's params and re-opens its screen, which replaces this one.
                SoundUi.confirm(player);
                if (onChosen != null) {
                    onChosen.accept(tune.copy());
                }
            }
            case PRESET -> savePreset(player);
        }
    }

    private void savePreset(Player player) {
        if (presetName != null) {
            List<ActionInstance> body = library.get(presetName);
            if (body != null) {
                body.clear();
                body.add(TuneActions.toAction(tune.copy()));
                library.save();
            }
            SoundUi.confirm(player);
            SoundUi.pit(player, NamedTextColor.LIGHT_PURPLE, Strings.text(player, "sound.sound-studio.saved-title"),
                    Strings.text(player, "sound.sound-studio.saved", "name", presetName));
            back.accept(player);
            return;
        }
        promptSave(player, library, false);
    }

    /**
     * CHOOSE mode: saves the tune as a preset in the player's primary library (house if they manage this sandbox, else
     * personal), then re-opens.
     */
    private void saveToLibrary(Player player) {
        House house = SandboxServices.editableHouse(player, Capability.SCRIPTING);
        List<PresetLibrary> libraries = SandboxServices.presets().librariesFor(player, house);
        if (libraries.isEmpty()) {
            SoundUi.fail(player);
            reopen(player);
            return;
        }
        promptSave(player, libraries.get(0), true);
    }

    private void promptSave(Player player, PresetLibrary lib, boolean stayInStudio) {
        SignUX.display(player, SignUX.inputLines(Strings.text(player, "sound.sound-studio.tune-name-prompt")), inputs -> {
            String trimmed = inputs[0].trim();
            if (trimmed.isEmpty()) {
                SoundUi.fail(player);
                reopen(player);
                return;
            }
            if (lib.exists(trimmed)) {
                SoundUi.fail(player);
                SoundUi.pitError(player, Strings.text(player, "sound.sound-studio.error.name-exists", "name", trimmed));
                reopen(player);
                return;
            }
            List<ActionInstance> body = lib.create(trimmed);
            if (body == null) {
                SoundUi.fail(player);
                reopen(player);
                return;
            }
            body.add(TuneActions.toAction(tune.copy()));
            lib.save();
            SoundUi.confirm(player);
            SoundUi.pit(player, NamedTextColor.LIGHT_PURPLE, Strings.text(player, "sound.sound-studio.saved-title"),
                    Strings.text(player, "sound.sound-studio.saved-to-library", "name", trimmed, "library", lib.label()));
            if (stayInStudio) {
                reopen(player);
            } else {
                back.accept(player);
            }
        });
    }

    private void reopen(Player player) {
        reload().display(player);
    }

    private static String seconds(int ticks) {
        return (Math.round(ticks / 20.0 * 10.0) / 10.0) + "s";
    }

    private static String trim(double value) {
        if (value == Math.rint(value) && !Double.isInfinite(value)) {
            return String.valueOf((long) value);
        }
        return String.valueOf(Math.round(value * 1000.0) / 1000.0);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
