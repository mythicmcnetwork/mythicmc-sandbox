package com.mythicmc.sandboxmc.sound;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.Cta;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.preset.PresetLibrary;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.function.Consumer;

/** Manage screen for one tune: edit, preview, rename, duplicate, delete (delegated to the {@link PresetLibrary}). */
public final class TuneMenu extends ChestMenu {

    private static final String C_EDIT = "#4FD6E0";
    private static final String C_TEST = "#FCCA56";
    private static final String C_RENAME = "#7BE05D";
    private static final String C_DUP = "#8AB4F8";

    private final PresetLibrary library;
    private final String name;
    private final Consumer<Player> back;

    public TuneMenu(PresetLibrary library, String name, Consumer<Player> back) {
        super("Tune", ChestSize.FOUR);
        this.library = library;
        this.name = name;
        this.back = back;
        setTitleFunction(player -> MiniText.mm(Strings.text(player, "sound.tune-menu.title", "name", name)));
    }

    @Override
    protected void registerButtons() {
        Tune tune = TunesMenu.tuneOf(library, name);

        // A tune written in the grid opens in the grid; one written note by note has no stored grid and stays in the
        // note editor, since rebuilding a grid would be a guess.
        boolean grid = SequencerMenu.hasPattern(library.get(name));
        reg(11, new TunesMenu.ViewerButton(player -> {
            Lore editLore = new Lore();
            editLore.wrap(Strings.text(player, grid ? "sound.tune-menu.edit.grid-description" : "sound.tune-menu.edit.list-description"));
            editLore.addEmpty();
            editLore.add(Cta.click(player, Strings.text(player, "sound.tune-menu.edit.cta")));
            return MenuStack.of(grid ? Material.JUKEBOX : Material.NOTE_BLOCK,
                    MiniText.mm("<" + C_EDIT + ">" + Strings.text(player, grid ? "sound.tune-menu.edit.grid-title" : "sound.tune-menu.edit.list-title")), editLore);
        }, player -> {
                    if (grid) {
                        SequencerMenu.openEditPreset(player, library, name, back);
                    } else {
                        SoundStudioMenu.openEditPreset(player, library, name, back);
                    }
                }));

        reg(12, new TunesMenu.ViewerButton(player -> {
            Lore lore = new Lore();
            lore.add(Strings.text(player, "sound.tune-menu.notes-duration", "count", tune.steps.size(), "duration", seconds(tune.durationTicks())));
            lore.addEmpty(); lore.add(Cta.click(player, Strings.text(player, "sound.tune-menu.preview.cta")));
            return MenuStack.of(Material.JUKEBOX, MiniText.mm("<" + C_TEST + ">" + Strings.text(player, "sound.tune-menu.preview.title")), lore);
        }, this::preview));

        reg(13, new TunesMenu.ViewerButton(player -> {
            Lore lore = new Lore().add(Strings.text(player, "sound.tune-menu.rename.description"));
            lore.addEmpty(); lore.add(Cta.click(player, Strings.text(player, "sound.tune-menu.rename.cta")));
            return MenuStack.of(Material.NAME_TAG, MiniText.mm("<" + C_RENAME + ">" + Strings.text(player, "sound.tune-menu.rename.title")), lore);
        }, this::promptRename));

        reg(14, new TunesMenu.ViewerButton(player -> {
            Lore lore = new Lore().wrap(Strings.text(player, "sound.tune-menu.duplicate.description"));
            lore.addEmpty(); lore.add(Cta.click(player, Strings.text(player, "sound.tune-menu.duplicate.cta")));
            return MenuStack.of(Material.BOOK, MiniText.mm("<" + C_DUP + ">" + Strings.text(player, "sound.tune-menu.duplicate.title")), lore);
        }, this::promptDuplicate));

        reg(15, new TunesMenu.ViewerButton(player -> {
            Lore lore = new Lore().add(Strings.text(player, "sound.tune-menu.delete.description"));
            lore.addEmpty(); lore.add(Cta.click(player, Strings.text(player, "sound.tune-menu.delete.cta")));
            return MenuStack.of(Material.TNT, MiniText.mm("<red>" + Strings.text(player, "sound.tune-menu.delete.title", "name", name)), lore);
        }, this::confirmDelete));

        reg(size.bottomCenter() - 1, SoundUi.back(Strings.text("sound.sound-studio.title"), back));
        reg(size.bottomCenter(), SoundUi.close());
    }

    private void preview(Player player) {
        Tune tune = TunesMenu.tuneOf(library, name);
        if (tune.isEmpty()) {
            SoundUi.fail(player);
            return;
        }
        // Sound plays with the inventory open, so this screen stays up.
        TunePlayer.play(player, tune);
    }

    private void promptRename(Player player) {
        SignUX.display(player, SignUX.inputLines(Strings.text(player, "sound.tune-menu.rename.prompt")), inputs -> {
            String trimmed = inputs[0].trim();
            if (trimmed.isEmpty() || trimmed.equals(name)) {
                SoundUi.fail(player);
                reopen(player);
                return;
            }
            if (library.rename(name, trimmed)) {
                SoundUi.confirm(player);
            SoundUi.pit(player, NamedTextColor.LIGHT_PURPLE, Strings.text(player, "sound.tune-menu.rename.success-title"),
                    Strings.text(player, "sound.tune-menu.rename.success", "name", trimmed));
                new TuneMenu(library, trimmed, back).display(player);
            } else {
                SoundUi.fail(player);
            SoundUi.pitError(player, Strings.text(player, "sound.tune-menu.rename.error", "name", trimmed));
                reopen(player);
            }
        });
    }

    private void promptDuplicate(Player player) {
        SignUX.display(player, SignUX.inputLines(Strings.text(player, "sound.tune-menu.copy.prompt")), inputs -> {
            String trimmed = inputs[0].trim();
            if (trimmed.isEmpty()) {
                SoundUi.fail(player);
                reopen(player);
                return;
            }
            if (library.duplicate(name, trimmed)) {
                SoundUi.confirm(player);
            SoundUi.pit(player, NamedTextColor.LIGHT_PURPLE, Strings.text(player, "sound.tune-menu.copy.success-title"),
                    Strings.text(player, "sound.tune-menu.copy.success", "name", trimmed));
                new TuneMenu(library, trimmed, back).display(player);
            } else {
                SoundUi.fail(player);
            SoundUi.pitError(player, Strings.text(player, "sound.tune-menu.copy.error", "name", trimmed));
                reopen(player);
            }
        });
    }

    private void confirmDelete(Player player) {
        ItemStack question = MenuStack.of(Material.TNT,
                MiniText.mm("<red>" + Strings.text(player, "sound.tune-menu.delete.title", "name", name)),
                new Lore().add(Strings.text(player, "sound.tune-menu.delete.question")));
        new SoundConfirmMenu(Strings.text(player, "sound.tune-menu.delete.dialog-title"), question,
                p -> {
                    library.delete(name);
                    SoundUi.confirm(p);
                    SoundUi.pit(p, NamedTextColor.RED, Strings.text(p, "sound.tune-menu.delete.success-title"),
                            Strings.text(p, "sound.tune-menu.delete.success", "name", name));
                    back.accept(p);
                },
                this::reopen).display(player);
    }

    private void reopen(Player player) {
        reload().display(player);
    }

    private static String seconds(int ticks) {
        return (Math.round(ticks / 20.0 * 10.0) / 10.0) + "s";
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
