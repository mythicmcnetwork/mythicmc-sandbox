package com.mythicmc.sandboxmc.sound;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Edits one note of a tune in place (sound, pitch via {@link NotePicker} or raw 0.5-2.0, volume, category, gap before
 * the next). Nothing is written to a library until the studio's Apply.
 */
public final class TuneNoteMenu extends ChestMenu {

    private static final String C_SOUND = "#4FD6E0";
    private static final String C_CATEGORY = "#F57AB0";
    private static final String C_PITCH = "#B06BFF";
    private static final String C_VOLUME = "#9BE86B";
    private static final String C_DELAY = "#9FB4FF";
    private static final String C_PREVIEW = "#FCCA56";

    private final Tune tune;
    private final int index;
    private final Consumer<Player> back;

    public TuneNoteMenu(Tune tune, int index, Consumer<Player> back) {
        super("Note", ChestSize.FOUR);
        this.tune = tune;
        this.index = index;
        this.back = back;
        setTitleFunction(player -> MiniText.mm(Strings.text(player, "sound.tune-note-menu.title", "index", index + 1)));
    }

    private TuneStep step() {
        return index >= 0 && index < tune.steps.size() ? tune.steps.get(index) : null;
    }

    @Override
    protected void registerButtons() {
        // Back/Close first, so even the "note is gone" case below has an escape.
        reg(size.bottomCenter() - 1, SoundUi.back("Sound Studio", back));
        reg(size.bottomCenter(), SoundUi.close());

        TuneStep step = step();
        if (step == null) {
            // The note was deleted underneath us: leave just Back/Close so the player isn't trapped.
            return;
        }

        reg(10, new TunesMenu.ViewerButton(p -> soundButton(step, p), p -> SoundPicker.open(p, step, this::reopen)));
        reg(11, new TunesMenu.ViewerButton(p -> pitchButton(step, p), p -> NotePicker.open(p, step, this::reopen), this::editRawPitch));
        reg(16, new TunesMenu.ViewerButton(p -> categoryButton(step, p), p -> SourcePicker.open(p, step, this::reopen)));
        reg(12, new TunesMenu.ViewerButton(p -> volumeButton(step, p), this::editVolume));
        reg(13, new TunesMenu.ViewerButton(p -> delayButton(step, p), this::editDelay));
        reg(14, new TunesMenu.ViewerButton(p -> previewButton(step, p), p -> p.playSound(step.toSound())));
        reg(15, new TunesMenu.ViewerButton(p -> deleteButton(p), this::confirmDelete));
    }

    private ItemStack soundButton(TuneStep step, Player player) {
        Lore lore = new Lore();
        lore.add(Strings.text(player, "sound.tune-note-menu.sound.description"));
        lore.addEmpty();
        lore.add(Strings.text(player, "sound.tune-note-menu.now", "value", SoundPicker.prettyName(step.sound)));
        lore.addEmpty();
        lore.add(Strings.text(player, "sound.tune-note-menu.sound.cta"));
        return MenuStack.of(SoundIcons.iconFor(step.sound), MiniText.mm("<" + C_SOUND + ">" + Strings.text(player, "sound.tune-note-menu.sound.title")), lore);
    }

    private ItemStack pitchButton(TuneStep step, Player player) {
        Lore lore = new Lore();
        lore.add(Strings.text(player, "sound.tune-note-menu.pitch.description"));
        lore.addEmpty();
        lore.add(Strings.text(player, "sound.tune-note-menu.now-pitch", "note", Notes.nameFor(step.pitch), "pitch", trim(step.pitch)));
        lore.addEmpty();
        lore.add(Strings.text(player, "sound.tune-note-menu.pitch.pick-cta"));
        lore.add(Strings.text(player, "sound.tune-note-menu.pitch.raw-cta"));
        return MenuStack.of(Material.NOTE_BLOCK, MiniText.mm("<" + C_PITCH + ">" + Strings.text(player, "sound.tune-note-menu.pitch.title")), lore);
    }

    private ItemStack categoryButton(TuneStep step, Player player) {
        Lore lore = new Lore();
        lore.wrap(Strings.text(player, "sound.tune-note-menu.category.description"));
        lore.addEmpty();
        lore.add(Strings.text(player, "sound.tune-note-menu.now", "value", step.source.toLowerCase(Locale.ROOT)));
        lore.addEmpty();
        lore.add(Strings.text(player, "sound.tune-note-menu.category.cta"));
        return MenuStack.of(Material.JUKEBOX, MiniText.mm("<" + C_CATEGORY + ">" + Strings.text(player, "sound.tune-note-menu.category.title")), lore);
    }

    private ItemStack volumeButton(TuneStep step, Player player) {
        Lore lore = new Lore();
        lore.add(Strings.text(player, "sound.tune-note-menu.volume.description"));
        lore.add(Strings.text(player, "sound.tune-note-menu.volume.range"));
        lore.addEmpty();
        lore.add(Strings.text(player, "sound.tune-note-menu.now", "value", trim(step.volume)));
        lore.addEmpty();
        lore.add(Strings.text(player, "sound.tune-note-menu.volume.cta"));
        return MenuStack.of(Material.BELL, MiniText.mm("<" + C_VOLUME + ">" + Strings.text(player, "sound.tune-note-menu.volume.title")), lore);
    }

    private ItemStack delayButton(TuneStep step, Player player) {
        Lore lore = new Lore();
        lore.add(Strings.text(player, "sound.tune-note-menu.delay.description"));
        lore.add(Strings.text(player, "sound.tune-note-menu.delay.explanation"));
        lore.addEmpty();
        lore.add(Strings.text(player, "sound.tune-note-menu.delay.current", "ticks", step.delay));
        lore.addEmpty();
        lore.add(Strings.text(player, "sound.tune-note-menu.delay.cta"));
        return MenuStack.of(Material.CLOCK, MiniText.mm("<" + C_DELAY + ">" + Strings.text(player, "sound.tune-note-menu.delay.title")), lore);
    }

    private ItemStack previewButton(TuneStep step, Player player) {
        Lore lore = new Lore();
        lore.add(Strings.text(player, "sound.tune-note-menu.preview.description"));
        lore.addEmpty();
        lore.add(Strings.text(player, "sound.tune-note-menu.preview.cta"));
        return MenuStack.of(Material.JUKEBOX, MiniText.mm("<" + C_PREVIEW + ">" + Strings.text(player, "sound.tune-note-menu.preview.title")), lore);
    }

    private ItemStack deleteButton(Player player) {
        Lore lore = new Lore();
        lore.add(Strings.text(player, "sound.tune-note-menu.delete.description"));
        lore.addEmpty();
        lore.add(Strings.text(player, "sound.tune-note-menu.delete.cta"));
        return MenuStack.of(Material.TNT, MiniText.mm("<red>" + Strings.text(player, "sound.tune-note-menu.delete.title")), lore);
    }

    private void editRawPitch(Player player) {
        TuneStep step = step();
        if (step == null) {
            back.accept(player);
            return;
        }
        editNumber(player, Strings.text(player, "sound.tune-note-menu.prompt.pitch"), trim(step.pitch), text -> {
            try {
                float v = Float.parseFloat(text.trim());
                if (v < 0.5f || v > 2.0f) {
                    throw new NumberFormatException("out of range");
                }
                step.pitch = v;
                SoundUi.confirm(player);
            } catch (NumberFormatException e) {
                SoundUi.fail(player);
            }
        });
    }

    private void editVolume(Player player) {
        TuneStep step = step();
        if (step == null) {
            back.accept(player);
            return;
        }
        editNumber(player, Strings.text(player, "sound.tune-note-menu.prompt.volume"), trim(step.volume), text -> {
            try {
                float v = Float.parseFloat(text.trim());
                if (v <= 0f || v > 10f) {
                    throw new NumberFormatException("out of range");
                }
                step.volume = v;
                SoundUi.confirm(player);
            } catch (NumberFormatException e) {
                SoundUi.fail(player);
            }
        });
    }

    private void editDelay(Player player) {
        TuneStep step = step();
        if (step == null) {
            back.accept(player);
            return;
        }
        editNumber(player, Strings.text(player, "sound.tune-note-menu.prompt.delay"), String.valueOf(step.delay), text -> {
            try {
                int v = Integer.parseInt(text.trim());
                if (v < 0 || v > 200) {
                    throw new NumberFormatException("out of range");
                }
                step.delay = v;
                SoundUi.confirm(player);
            } catch (NumberFormatException e) {
                SoundUi.fail(player);
            }
        });
    }

    private void confirmDelete(Player player) {
        ItemStack question = MenuStack.of(Material.TNT,
                MiniText.mm("<red>" + Strings.text(player, "sound.tune-note-menu.delete.question-title", "index", index + 1)),
                new Lore().add(Strings.text(player, "sound.tune-note-menu.delete.question")));
        new SoundConfirmMenu(Strings.text(player, "sound.tune-note-menu.delete.confirm-title"), question,
                p -> {
                    if (index >= 0 && index < tune.steps.size()) {
                        tune.steps.remove(index);
                    }
                    SoundUi.confirm(p);
                    back.accept(p);
                },
                this::reopen).display(player);
    }

    private void editNumber(Player player, String label, String current, Consumer<String> set) {
        SignUX.display(player, SignUX.inputLines(label, Strings.text(player, "sound.tune-note-menu.prompt.current", "value", current)), inputs -> {
            set.accept(inputs[0] == null ? "" : inputs[0]);
            reopen(player);
        });
    }

    private void reopen(Player player) {
        reload().display(player);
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
