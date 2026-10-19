package com.mythicmc.sandboxmc.sound;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.preset.PresetLibrary;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The one place a tune is chosen for a sound param: a saved tune, a built-in starter, or composed in the Sound Studio.
 * The result goes to {@code onChosen}; Back goes to {@code back}.
 */
public final class TuneChooser extends ChestMenu {

    private static final int SLOT_SAVED = 11;
    private static final int SLOT_STARTERS = 13;
    private static final int SLOT_CREATE = 15;

    private final House house;
    private final Tune current;
    private final List<TuneEntry> saved;
    private final Consumer<Tune> onChosen;
    private final Consumer<Player> back;

    private TuneChooser(House house, Tune current, List<TuneEntry> saved,
                        Consumer<Tune> onChosen, Consumer<Player> back) {
        super(Strings.text("sound.tune-chooser.title"), ChestSize.FOUR);
        this.house = house;
        this.current = current;
        this.saved = saved;
        this.onChosen = onChosen;
        this.back = back;
        setTitleFunction(player -> MiniText.mm(Strings.text(player, "sound.tune-chooser.title")));
    }

    public static void open(Player player, House house, Tune current,
                            Consumer<Tune> onChosen, Consumer<Player> back) {
        new TuneChooser(house, current, savedEntries(player, house), onChosen, back).display(player);
    }

    private void reopen(Player player) {
        open(player, house, current, onChosen, back);
    }

    @Override
    protected void registerButtons() {
        reg(SLOT_SAVED, new TunesMenu.ViewerButton(player -> {
            Lore lore = new Lore();
            lore.add(Strings.text(player, "sound.tune-chooser.saved.description"));
            lore.addEmpty();
            lore.add(Strings.text(player, "sound.tune-chooser.saved.count", "count", saved.size()));
            lore.addEmpty();
            lore.add("<cta>" + Strings.text(player, "sound.tune-chooser.saved.cta"));
            return MenuStack.of(Material.CHEST, MiniText.mm("<#5AD6F0>" + Strings.text(player, "sound.tune-chooser.saved.title")), lore);
        }, this::openSaved));

        reg(SLOT_STARTERS, new TunesMenu.ViewerButton(player -> {
            Lore lore = new Lore().add(Strings.text(player, "sound.tune-chooser.starters.description"));
            lore.addEmpty();
            lore.add("<cta>" + Strings.text(player, "sound.tune-chooser.starters.cta"));
            return MenuStack.of(Material.MUSIC_DISC_CAT, MiniText.mm("<#B06BFF>" + Strings.text(player, "sound.tune-chooser.starters.title")), lore);
        }, this::openStarters));

        reg(SLOT_CREATE, new TunesMenu.ViewerButton(player -> {
            Lore lore = new Lore().wrap(Strings.text(player, "sound.tune-chooser.create.description"));
            lore.addEmpty();
            lore.add("<cta>" + Strings.text(player, "sound.tune-chooser.create.cta"));
            return MenuStack.of(Material.NOTE_BLOCK, MiniText.mm("<#3DDC84>" + Strings.text(player, "sound.tune-chooser.create.title")), lore);
        }, this::createNew));

        reg(size.bottomCenter() - 1, SoundUi.back("Back", back));
        reg(size.bottomCenter(), SoundUi.close());
    }

    private void openSaved(Player player) {
        new TunePicker(Strings.text(player, "sound.tune-chooser.saved.title"), saved, onChosen, this::reopen).display(player);
    }

    private void openStarters(Player player) {
        new TunePicker(Strings.text(player, "sound.tune-chooser.starters.title"), SoundCatalog.starters(player), onChosen, this::reopen).display(player);
    }

    private void createNew(Player player) {
        SoundStudioMenu.openForChooser(player, current, onChosen, this::reopen);
    }

    private static List<TuneEntry> savedEntries(Player player, House house) {
        List<TuneEntry> out = new ArrayList<>();
        for (PresetLibrary library : SandboxServices.presets().librariesFor(player, house)) {
            for (String name : library.names()) {
                List<ActionInstance> body = library.get(name);
                if (TuneActions.isTunePreset(body)) {
                    out.add(new TuneEntry(name, TuneActions.fromAction(body.get(0))));
                }
            }
        }
        return out;
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
