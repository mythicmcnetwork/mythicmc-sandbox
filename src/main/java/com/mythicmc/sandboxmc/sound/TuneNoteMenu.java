package com.mythicmc.sandboxmc.sound;

import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoublePredicate;
import java.util.function.Function;

/**
 * Edits one note of a tune in place (sound, pitch, volume, category, gap before the next). Nothing is written to a
 * library until the studio's Apply.
 */
public final class TuneNoteMenu extends ChestMenu {

    private static final String KEYS = "sound.tune-note-menu";

    private final Tune tune;
    private final int index;
    private final Consumer<Player> back;

    public TuneNoteMenu(Tune tune, int index, Consumer<Player> back) {
        super("Note", ChestSize.FOUR);
        this.tune = tune;
        this.index = index;
        this.back = back;
        setTitleFunction(player -> MiniText.mm(text(player, "title", "index", index + 1)));
    }

    private static String text(Player player, String key, Object... args) {
        return Strings.text(player, KEYS + "." + key, args);
    }

    @Override
    protected void registerButtons() {
        reg(size.bottomCenter() - 1, SoundUi.back("sound-studio", back));
        reg(size.bottomCenter(), SoundUi.close());
        if (index < 0 || index >= tune.steps.size()) {
            // The note was deleted underneath us: leave just Back/Close so the player isn't trapped.
            return;
        }
        TuneStep step = tune.steps.get(index);

        reg(10, SoundUi.button(p -> tile(p, SoundIcons.iconFor(step.sound), "<#4FD6E0>", "sound", l -> l
                .add(text(p, "sound.description")).addEmpty()
                .add(text(p, "now", "value", SoundPicker.prettyName(step.sound))).addEmpty()
                .add(text(p, "sound.cta"))), p -> SoundPicker.open(p, step, this::reopen)));
        reg(11, SoundUi.button(p -> tile(p, Material.NOTE_BLOCK, "<#B06BFF>", "pitch", l -> l
                .add(text(p, "pitch.description")).addEmpty()
                .add(text(p, "now-pitch", "note", Notes.nameFor(step.pitch), "pitch", SoundUi.trim(step.pitch))).addEmpty()
                .add(text(p, "pitch.pick-cta")).add(text(p, "pitch.raw-cta"))),
                p -> StepPicker.notes(p, step, this::reopen),
                p -> editNumber(p, "pitch", SoundUi.trim(step.pitch), v -> v >= 0.5 && v <= 2.0, v -> step.pitch = (float) v)));
        reg(12, SoundUi.button(p -> tile(p, Material.BELL, "<#9BE86B>", "volume", l -> l
                .add(text(p, "volume.description")).add(text(p, "volume.range")).addEmpty()
                .add(text(p, "now", "value", SoundUi.trim(step.volume))).addEmpty()
                .add(text(p, "volume.cta"))),
                p -> editNumber(p, "volume", SoundUi.trim(step.volume), v -> v > 0 && v <= 10, v -> step.volume = (float) v)));
        reg(13, SoundUi.button(p -> tile(p, Material.CLOCK, "<#9FB4FF>", "delay", l -> l
                .add(text(p, "delay.description")).add(text(p, "delay.explanation")).addEmpty()
                .add(text(p, "delay.current", "ticks", step.delay)).addEmpty()
                .add(text(p, "delay.cta"))),
                p -> editNumber(p, "delay", String.valueOf(step.delay), v -> v == Math.rint(v) && v >= 0 && v <= 200,
                        v -> step.delay = (int) v)));
        reg(14, SoundUi.button(p -> tile(p, Material.JUKEBOX, "<#FCCA56>", "preview", l -> l
                .add(text(p, "preview.description")).addEmpty().add(text(p, "preview.cta"))), p -> p.playSound(step.toSound())));
        reg(15, SoundUi.button(p -> tile(p, Material.TNT, "<red>", "delete", l -> l
                .add(text(p, "delete.description")).addEmpty().add(text(p, "delete.cta"))), this::confirmDelete));
        reg(16, SoundUi.button(p -> tile(p, Material.JUKEBOX, "<#F57AB0>", "category", l -> l
                .wrap(text(p, "category.description")).addEmpty()
                .add(text(p, "now", "value", step.source.toLowerCase(Locale.ROOT))).addEmpty()
                .add(text(p, "category.cta"))), p -> StepPicker.sources(p, step, this::reopen)));
    }

    private static ItemStack tile(Player player, Material icon, String color, String key, Function<Lore, Lore> body) {
        return SoundUi.item(icon, color, text(player, key + ".title"), body.apply(new Lore()));
    }

    /** Prompts for a number; an unparsable or out-of-range entry plays the fail sound and changes nothing. */
    private void editNumber(Player player, String key, String current, DoublePredicate valid, DoubleConsumer set) {
        SignUX.display(player, SignUX.inputLines(text(player, "prompt." + key), text(player, "prompt.current", "value", current)), inputs -> {
            try {
                double value = Double.parseDouble(inputs[0].trim());
                if (!valid.test(value)) {
                    throw new NumberFormatException("out of range");
                }
                set.accept(value);
                SoundUi.confirm(player);
            } catch (NumberFormatException e) {
                SoundUi.fail(player);
            }
            reopen(player);
        });
    }

    private void confirmDelete(Player player) {
        new SoundConfirmMenu(text(player, "delete.confirm-title"), SoundUi.item(Material.TNT, "<red>",
                text(player, "delete.question-title", "index", index + 1), new Lore().add(text(player, "delete.question"))), p -> {
            if (index < tune.steps.size()) {
                tune.steps.remove(index);
            }
            SoundUi.confirm(p);
            back.accept(p);
        }, this::reopen).display(player);
    }

    private void reopen(Player player) {
        reload().display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
