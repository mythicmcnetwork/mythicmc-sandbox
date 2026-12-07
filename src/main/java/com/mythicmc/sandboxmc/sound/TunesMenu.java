package com.mythicmc.sandboxmc.sound;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.Cta;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.engine.preset.PresetLibrary;
import com.mythicmc.sandboxmc.menu.HouseManageMenu;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;
import java.util.function.Consumer;

/** The saved tunes (one-action {@code play_tune} presets) of one library the player can use, with a tab to switch library. */
public final class TunesMenu extends ChestMenu {

    private static final String C_NAME = "<#4FD6E0>";

    private final List<PresetLibrary> libraries;
    private final int activeLib;
    private final Consumer<Player> back;
    private final MenuList<String> list;

    private TunesMenu(List<PresetLibrary> libraries, int activeLib, Consumer<Player> back) {
        super(Strings.text("sound.sound-studio.title"));
        this.libraries = libraries;
        this.activeLib = libraries.isEmpty() ? 0 : Math.floorMod(activeLib, libraries.size());
        this.back = back;
        this.list = new MenuList<String>(this, ChestLayouts.INSIDE, this::tuneButton).withSearch(name -> name);
        setTitleFunction(player -> list.titleWithPages(MiniText.mm(Strings.text(player, "sound.sound-studio.title"))));
    }

    public static void open(Player player, Consumer<Player> back) {
        List<PresetLibrary> libs = SandboxServices.presets()
                .librariesFor(player, SandboxServices.editableHouse(player, Capability.SCRIPTING));
        new TunesMenu(libs, 0, back).display(player);
    }

    public static void openFor(Player player) {
        if (SandboxServices.editableHouse(player, Capability.SCRIPTING) == null) {
            SoundUi.fail(player);
            return;
        }
        open(player, p -> new HouseManageMenu().open(p));
    }

    private PresetLibrary active() {
        return libraries.get(activeLib);
    }

    @Override
    protected void registerButtons() {
        list.distribute(libraries.isEmpty() ? List.of()
                : active().names().stream().filter(name -> TuneActions.isTunePreset(active().get(name))).toList(), this::reg);
        if (!libraries.isEmpty()) {
            reg(4, libraryTab());
            // Two ways to write the same tune: the grid for rhythm, the note list for a melody with odd gaps.
            reg(size.minus(6), SoundUi.button(player -> {
                Lore lore = new Lore().wrap(Strings.text(player, "sound.tunes-menu.create.description")).addEmpty()
                        .add(Strings.text(player, "sound.tunes-menu.create.grid-description"))
                        .add(Strings.text(player, "sound.tunes-menu.create.list-description")).addEmpty()
                        .add(Cta.right(player, Strings.text(player, "sound.tunes-menu.create.grid-cta")))
                        .add(Cta.left(player, Strings.text(player, "sound.tunes-menu.create.studio-cta")));
                return SoundUi.item(Material.NOTE_BLOCK, "<#3DDC84>", Strings.text(player, "sound.tunes-menu.create.title"), lore);
            }, player -> SequencerMenu.openNewPreset(player, active(), this::reopen),
                    player -> SoundStudioMenu.openNewPreset(player, active(), this::reopen)));
        }
        if (back != null) {
            reg(size.bottomCenter() - 1, SoundUi.back("back", back));
        }
        reg(size.bottomCenter(), SoundUi.close());
    }

    private ChestButton tuneButton(String name) {
        Tune tune = SoundUi.tuneOf(active(), name);
        return SoundUi.button(player -> SoundUi.item(Material.JUKEBOX, C_NAME, name, new Lore()
                .add(Strings.text(player, "sound.tunes-menu.tune.duration", "count", tune.steps.size(),
                        "duration", SoundUi.seconds(tune.durationTicks())))
                .addEmpty().add(Cta.click(player, Strings.text(player, "sound.tunes-menu.tune.manage-cta")))), player -> {
            if (!active().exists(name)) {
                SoundUi.fail(player);
                reopen(player);
                return;
            }
            new TuneMenu(active(), name, this::reopen).display(player);
        });
    }

    private ChestButton libraryTab() {
        boolean switchable = libraries.size() > 1;
        return SoundUi.button(player -> {
            Lore lore = new Lore().add(Strings.text(player, "sound.tunes-menu.library.showing", "library", active().label()));
            if (switchable) {
                lore.addEmpty().add(Cta.click(player, Strings.text(player, "sound.tunes-menu.library.switch-cta")));
            }
            return SoundUi.item(active().icon(), C_NAME, Strings.text(player, "sound.tunes-menu.library.title",
                    "library", active().label()), lore);
        }, player -> {
            if (switchable) {
                new TunesMenu(libraries, activeLib + 1, back).display(player);
            }
        });
    }

    private void reopen(Player player) {
        reload().display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
