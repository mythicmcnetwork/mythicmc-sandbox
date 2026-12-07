package com.mythicmc.sandboxmc.sound;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.pagination.MenuPagination;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.preset.PresetLibrary;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.text.Strings;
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

    private static final String KEYS = "sound.tune-chooser";

    private final House house;
    private final Tune current;
    private final List<TuneEntry> saved;
    private final Consumer<Tune> onChosen;
    private final Consumer<Player> back;

    private TuneChooser(House house, Tune current, List<TuneEntry> saved, Consumer<Tune> onChosen, Consumer<Player> back) {
        super(Strings.text(KEYS + ".title"), ChestSize.FOUR);
        this.house = house;
        this.current = current;
        this.saved = saved;
        this.onChosen = onChosen;
        this.back = back;
        setTitleFunction(player -> MiniText.mm(text(player, "title")));
    }

    public static void open(Player player, House house, Tune current, Consumer<Tune> onChosen, Consumer<Player> back) {
        List<TuneEntry> saved = new ArrayList<>();
        for (PresetLibrary library : SandboxServices.presets().librariesFor(player, house)) {
            for (String name : library.names()) {
                List<ActionInstance> body = library.get(name);
                if (TuneActions.isTunePreset(body)) {
                    saved.add(new TuneEntry(name, TuneActions.fromAction(body.getFirst())));
                }
            }
        }
        new TuneChooser(house, current, saved, onChosen, back).display(player);
    }

    private static String text(Player player, String key, Object... args) {
        return Strings.text(player, KEYS + "." + key, args);
    }

    private void reopen(Player player) {
        open(player, house, current, onChosen, back);
    }

    @Override
    protected void registerButtons() {
        reg(11, SoundUi.button(p -> SoundUi.item(Material.CHEST, "<#5AD6F0>", text(p, "saved.title"), new Lore()
                .add(text(p, "saved.description")).addEmpty()
                .add(text(p, "saved.count", "count", saved.size())).addEmpty()
                .add("<cta>" + text(p, "saved.cta"))), p -> new Picker(text(p, "saved.title"), saved, onChosen, this::reopen).display(p)));
        reg(13, SoundUi.button(p -> SoundUi.item(Material.MUSIC_DISC_CAT, "<#B06BFF>", text(p, "starters.title"), new Lore()
                .add(text(p, "starters.description")).addEmpty()
                .add("<cta>" + text(p, "starters.cta"))),
                p -> new Picker(text(p, "starters.title"), SoundCatalog.starters(p), onChosen, this::reopen).display(p)));
        reg(15, SoundUi.button(p -> SoundUi.item(Material.NOTE_BLOCK, "<#3DDC84>", text(p, "create.title"), new Lore()
                .wrap(text(p, "create.description")).addEmpty()
                .add("<cta>" + text(p, "create.cta"))), p -> SoundStudioMenu.openForChooser(p, current, onChosen, this::reopen)));
        reg(size.bottomCenter() - 1, SoundUi.back("back", back));
        reg(size.bottomCenter(), SoundUi.close());
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }

    /** A paginated list of pickable tunes: left-click picks a copy, right-click previews. */
    private static final class Picker extends ChestMenu {

        private final List<TuneEntry> entries;
        private final Consumer<Tune> onChosen;
        private final Consumer<Player> back;
        private final MenuPagination pagination = new MenuPagination(this, ChestLayouts.INSIDE);

        Picker(String title, List<TuneEntry> entries, Consumer<Tune> onChosen, Consumer<Player> back) {
            super(title);
            this.entries = entries;
            this.onChosen = onChosen;
            this.back = back;
            setTitleFunction(player -> pagination.titleWithPages(MiniText.mm(title)));
        }

        @Override
        protected void registerButtons() {
            pagination.distribute(entries, (slot, entry) -> SoundUi.button(p -> SoundUi.item(Material.JUKEBOX, "<#4FD6E0>",
                    entry.name(), new Lore()
                            .add(Strings.text(p, "sound.tune-picker.details", "count", entry.tune().size(),
                                    "duration", SoundUi.seconds(entry.tune().durationTicks())))
                            .addEmpty()
                            .add(Strings.text(p, "sound.tune-picker.use-cta"))
                            .add(Strings.text(p, "sound.tune-picker.preview-cta"))), p -> {
                SoundUi.confirm(p);
                onChosen.accept(entry.tune().copy());
            }, p -> TunePlayer.play(p, entry.tune())), this::reg);
            reg(size.bottomCenter() - 1, SoundUi.back("back", back));
            reg(size.bottomCenter(), SoundUi.close());
        }

        @Override
        protected MenuGate gate() {
            return Gates.of(Capability.SCRIPTING);
        }
    }
}
