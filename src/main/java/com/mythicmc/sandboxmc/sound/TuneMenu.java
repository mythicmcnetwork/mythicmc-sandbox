package com.mythicmc.sandboxmc.sound;

import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.Cta;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.engine.preset.PresetLibrary;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.function.BiPredicate;
import java.util.function.Consumer;

/** Manage screen for one tune: edit, preview, rename, duplicate, delete (delegated to the {@link PresetLibrary}). */
public final class TuneMenu extends ChestMenu {

    private static final String KEYS = "sound.tune-menu";

    private final PresetLibrary library;
    private final String name;
    private final Consumer<Player> back;

    public TuneMenu(PresetLibrary library, String name, Consumer<Player> back) {
        super("Tune", ChestSize.FOUR);
        this.library = library;
        this.name = name;
        this.back = back;
        setTitleFunction(player -> MiniText.mm(text(player, "title", "name", name)));
    }

    private static String text(Player player, String key, Object... args) {
        return Strings.text(player, KEYS + "." + key, args);
    }

    @Override
    protected void registerButtons() {
        Tune tune = SoundUi.tuneOf(library, name);
        // A tune written in the grid opens in the grid; one written note by note has no stored grid and stays in the
        // note editor, since rebuilding a grid would be a guess.
        boolean grid = SequencerMenu.hasPattern(library.get(name));
        String mode = grid ? "grid" : "list";
        reg(11, SoundUi.button(p -> SoundUi.item(grid ? Material.JUKEBOX : Material.NOTE_BLOCK, "<#4FD6E0>",
                text(p, "edit." + mode + "-title"), new Lore().wrap(text(p, "edit." + mode + "-description")).addEmpty()
                        .add(Cta.click(p, text(p, "edit.cta")))), p -> {
            if (grid) {
                SequencerMenu.openEditPreset(p, library, name, back);
            } else {
                SoundStudioMenu.openEditPreset(p, library, name, back);
            }
        }));
        reg(12, SoundUi.button(p -> SoundUi.item(Material.JUKEBOX, "<#FCCA56>", text(p, "preview.title"), new Lore()
                .add(text(p, "notes-duration", "count", tune.steps.size(), "duration", SoundUi.seconds(tune.durationTicks())))
                .addEmpty().add(Cta.click(p, text(p, "preview.cta")))), this::preview));
        reg(13, SoundUi.button(p -> SoundUi.item(Material.NAME_TAG, "<#7BE05D>", text(p, "rename.title"), new Lore()
                .add(text(p, "rename.description")).addEmpty().add(Cta.click(p, text(p, "rename.cta")))),
                p -> promptCopy(p, "rename", true, library::rename)));
        reg(14, SoundUi.button(p -> SoundUi.item(Material.BOOK, "<#8AB4F8>", text(p, "duplicate.title"), new Lore()
                .wrap(text(p, "duplicate.description")).addEmpty().add(Cta.click(p, text(p, "duplicate.cta")))),
                p -> promptCopy(p, "copy", false, library::duplicate)));
        reg(15, SoundUi.button(p -> SoundUi.item(Material.TNT, "<red>", text(p, "delete.title", "name", name), new Lore()
                .add(text(p, "delete.description")).addEmpty().add(Cta.click(p, text(p, "delete.cta")))), this::confirmDelete));
        reg(size.bottomCenter() - 1, SoundUi.back("sound-studio", back));
        reg(size.bottomCenter(), SoundUi.close());
    }

    private void preview(Player player) {
        Tune tune = SoundUi.tuneOf(library, name);
        if (tune.isEmpty()) {
            SoundUi.fail(player);
            return;
        }
        TunePlayer.play(player, tune);
    }

    /** Renames or duplicates under a name the player types; {@code key} is {@code rename} or {@code copy}. */
    private void promptCopy(Player player, String key, boolean rejectSame, BiPredicate<String, String> op) {
        SignUX.display(player, SignUX.inputLines(text(player, key + ".prompt")), inputs -> {
            String target = inputs[0].trim();
            if (target.isEmpty() || rejectSame && target.equals(name)) {
                SoundUi.fail(player);
                reopen(player);
            } else if (op.test(name, target)) {
                SoundUi.confirm(player);
                SoundUi.pit(player, NamedTextColor.LIGHT_PURPLE, text(player, key + ".success-title"),
                        text(player, key + ".success", "name", target));
                new TuneMenu(library, target, back).display(player);
            } else {
                SoundUi.fail(player);
                SoundUi.pitError(player, text(player, key + ".error", "name", target));
                reopen(player);
            }
        });
    }

    private void confirmDelete(Player player) {
        new SoundConfirmMenu(text(player, "delete.dialog-title"), SoundUi.item(Material.TNT, "<red>",
                text(player, "delete.title", "name", name), new Lore().add(text(player, "delete.question"))), p -> {
            library.delete(name);
            SoundUi.confirm(p);
            SoundUi.pit(p, NamedTextColor.RED, text(p, "delete.success-title"), text(p, "delete.success", "name", name));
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
