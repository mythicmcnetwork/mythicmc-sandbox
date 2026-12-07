package com.mythicmc.sandboxmc.sound;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.pagination.MenuPagination;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.engine.preset.PresetLibrary;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.sound.SoundUi.Target;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.List;
import java.util.function.Consumer;
import java.util.stream.IntStream;

/**
 * The Sound Studio composer: a paginated list of one {@link Tune}'s notes; shift-click slides a note earlier or later.
 * Apply saves a one-action {@code play_tune} preset or hands the tune back to a caller.
 */
public final class SoundStudioMenu extends ChestMenu {

    private static final String KEYS = "sound.sound-studio";

    private final Tune tune;
    private final Target target;
    private final Consumer<Player> back;
    private final MenuPagination pagination = new MenuPagination(this, ChestLayouts.INSIDE);

    public static void openNewPreset(Player player, PresetLibrary library, Consumer<Player> back) {
        new SoundStudioMenu(SoundCatalog.chime(), new Target.Preset(library, null), back).display(player);
    }

    public static void openEditPreset(Player player, PresetLibrary library, String name, Consumer<Player> back) {
        new SoundStudioMenu(SoundUi.tuneOf(library, name), new Target.Preset(library, name), back).display(player);
    }

    /** Composes a copy of {@code seed} (a starter chime when empty); Apply hands the result to {@code onChosen}. */
    public static void openForChooser(Player player, Tune seed, Consumer<Tune> onChosen, Consumer<Player> back) {
        Tune start = seed == null || seed.isEmpty() ? SoundCatalog.chime() : seed.copy();
        new SoundStudioMenu(start, new Target.Choose(onChosen), back).display(player);
    }

    private SoundStudioMenu(Tune tune, Target target, Consumer<Player> back) {
        super(Strings.text(KEYS + ".title"));
        this.tune = tune;
        this.target = target;
        this.back = back;
        setTitleFunction(player -> pagination.titleWithPages(MiniText.mm(target instanceof Target.Preset(var _, var name)
                && name != null ? Strings.text(player, KEYS + ".tune-title", "name", name) : Strings.text(player, KEYS + ".title"))));
    }

    @Override
    protected void registerButtons() {
        pagination.distribute(IntStream.range(0, tune.steps.size()).boxed().toList(), (slot, index) -> note(index), this::reg);
        // Add-note is a permanent control, not a content tile, so it stays reachable when a page is full.
        reg(size.minus(7), SoundUi.button(p -> tile(p, Material.NOTE_BLOCK, "<#3DDC84>", "add"), this::addNote));
        reg(size.minus(6), SoundUi.button(p -> {
            Lore lore = new Lore().add(Strings.text(p, KEYS + ".preview.description"))
                    .add(Strings.text(p, KEYS + ".preview.duration", "count", tune.steps.size(), "duration",
                            SoundUi.seconds(tune.durationTicks())));
            return SoundUi.item(Material.JUKEBOX, "<#FCCA56>", Strings.text(p, KEYS + ".preview.title"),
                    lore.addEmpty().add("<cta>" + Strings.text(p, KEYS + ".preview.cta")));
        }, this::preview));
        reg(size.minus(2), SoundUi.button(p -> SoundUi.item(Material.NETHER_STAR, "<#2EE6A0>", SoundUi.applyTitle(p, KEYS, target),
                new Lore().wrap("<gray>" + SoundUi.applyDescription(p, KEYS, target)).addEmpty()
                        .add("<cta>" + Strings.text(p, KEYS + ".apply.cta"))), this::apply));
        if (target instanceof Target.Choose) {
            reg(size.minus(1), SoundUi.button(p -> tile(p, Material.BOOK, "<#F0B23D>", "save"), this::saveToLibrary));
        }
        reg(size.bottomCenter() - 1, SoundUi.back("back", back));
        reg(size.bottomCenter(), SoundUi.close());
    }

    private static ItemStack tile(Player player, Material icon, String color, String key) {
        String at = KEYS + "." + key;
        return SoundUi.item(icon, color, Strings.text(player, at + ".title"), new Lore().wrap(Strings.text(player, at + ".description"))
                .addEmpty().add("<cta>" + Strings.text(player, at + ".cta")));
    }

    private ChestButton note(int index) {
        return new ChestButton() {
            @Override public ItemStack renderButton(Player player) {
                TuneStep step = tune.steps.get(index);
                Lore lore = new Lore().add("<gray>" + SoundPicker.prettyName(step.sound))
                        .add(Strings.text(player, KEYS + ".note.volume-delay", "volume", SoundUi.trim(step.volume), "delay", step.delay))
                        .addEmpty()
                        .add("<cta>" + Strings.text(player, KEYS + ".note.edit-cta"))
                        .add("<yellow>" + Strings.text(player, KEYS + ".note.move-cta"));
                return SoundUi.item(SoundIcons.iconFor(step.sound), "<#4FD6E0>", Strings.text(player, KEYS + ".note.title",
                        "index", index + 1, "note", Notes.nameFor(step.pitch)), lore);
            }
            @Override public void clickButton(Player player, ButtonClick click) {
                if (click.isSneakClick()) {
                    move(player, index, click.isRightClick() ? index + 1 : index - 1);
                } else if (!click.isRightClick()) {
                    new TuneNoteMenu(tune, index, SoundStudioMenu.this::reopen).display(player);
                }
            }
        };
    }

    private void move(Player player, int from, int to) {
        if (to < 0 || to >= tune.steps.size()) {
            SoundUi.fail(player);
            return;
        }
        tune.steps.add(to, tune.steps.remove(from));
        SoundUi.confirm(player);
        reopen(player);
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
        TunePlayer.play(player, tune.copy());
    }

    private void apply(Player player) {
        if (tune.isEmpty()) {
            SoundUi.fail(player);
            SoundUi.pitError(player, Strings.text(player, KEYS + ".error.empty"));
            return;
        }
        SoundUi.apply(player, target, KEYS, tune.copy(), TuneActions.toAction(tune.copy()), back, this::reopen);
    }

    /** Saves a chosen tune as a new preset in the player's first library (house if they manage this sandbox). */
    private void saveToLibrary(Player player) {
        List<PresetLibrary> libraries = SandboxServices.presets()
                .librariesFor(player, SandboxServices.editableHouse(player, Capability.SCRIPTING));
        if (libraries.isEmpty()) {
            SoundUi.fail(player);
            reopen(player);
            return;
        }
        SoundUi.saveNew(player, libraries.getFirst(), KEYS, TuneActions.toAction(tune.copy()), this::reopen, this::reopen);
    }

    private void reopen(Player player) {
        reload().display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
