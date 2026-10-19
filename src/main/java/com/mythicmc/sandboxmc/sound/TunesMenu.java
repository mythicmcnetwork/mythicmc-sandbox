package com.mythicmc.sandboxmc.sound;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.builtin.StaticButton;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.Cta;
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
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * The Sound Studio as a list of saved tunes (one-action {@code play_tune} presets) across the libraries the player can
 * use (house and personal) via a tab. Filters the preset libraries to tunes and edits them in {@link SoundStudioMenu}.
 */
public final class TunesMenu extends ChestMenu {

    private static final String C_NAME = "#4FD6E0";
    private static final int SLOT_TAB = 4;

    private final List<PresetLibrary> libraries;
    private final int activeLib;
    private final Consumer<Player> back;
    private final MenuList<String> list;

    private TunesMenu(List<PresetLibrary> libraries, int activeLib, Consumer<Player> back) {
        super(Strings.text("sound.sound-studio.title"));
        this.libraries = libraries;
        this.activeLib = clamp(libraries, activeLib);
        this.back = back;
        this.list = new MenuList<String>(this, ChestLayouts.INSIDE, this::tuneButton)
                .withSearch(name -> name);
        setTitleFunction(player -> list.titleWithPages(MiniText.mm(Strings.text(player, "sound.sound-studio.title"))));
    }

    public static void open(Player player, Consumer<Player> back) {
        House house = SandboxServices.editableHouse(player, Capability.SCRIPTING);
        List<PresetLibrary> libs = SandboxServices.presets().librariesFor(player, house);
        new TunesMenu(libs, 0, back).display(player);
    }

    public static void openFor(Player player) {
        if (SandboxServices.editableHouse(player, Capability.SCRIPTING) == null) {
            SoundUi.fail(player);
            return;
        }
        open(player, p -> new com.mythicmc.sandboxmc.menu.HouseManageMenu().open(p));
    }

    private PresetLibrary active() {
        return libraries.get(activeLib);
    }

    static final class ViewerButton implements ChestButton {
        private final Function<Player, ItemStack> render;
        private final Consumer<Player> left;
        private final Consumer<Player> right;

        ViewerButton(Function<Player, ItemStack> render, Consumer<Player> left) { this(render, left, null); }
        ViewerButton(Function<Player, ItemStack> render, Consumer<Player> left, Consumer<Player> right) {
            this.render = render; this.left = left; this.right = right;
        }
        @Override public ItemStack renderButton(Player player) { return render.apply(player); }
        @Override public void clickButton(Player player, ButtonClick click) {
            // A right click runs the left action unless the tile has its own.
            Consumer<Player> action = click.isRightClick() && right != null ? right : left;
            if (action != null) action.accept(player);
        }
    }

    private static int clamp(List<PresetLibrary> libs, int idx) {
        return libs.isEmpty() ? 0 : Math.floorMod(idx, libs.size());
    }

    private List<String> tuneNames() {
        if (libraries.isEmpty()) {
            return List.of();
        }
        PresetLibrary lib = active();
        List<String> out = new ArrayList<>();
        for (String name : lib.names()) {
            if (TuneActions.isTunePreset(lib.get(name))) {
                out.add(name);
            }
        }
        return out;
    }

    @Override
    protected void registerButtons() {
        list.distribute(tuneNames(), this::reg);

        if (!libraries.isEmpty()) {
            reg(SLOT_TAB, libraryTab());

            // Two ways to write the same tune: the grid for rhythm, the note list for a melody with odd gaps.
            reg(size.minus(6), new ViewerButton(player -> {
                Lore createLore = new Lore();
                createLore.wrap(Strings.text(player, "sound.tunes-menu.create.description"));
                createLore.addEmpty();
                createLore.add(Strings.text(player, "sound.tunes-menu.create.grid-description"));
                createLore.add(Strings.text(player, "sound.tunes-menu.create.list-description"));
                createLore.addEmpty();
                createLore.add(Cta.right(player, Strings.text(player, "sound.tunes-menu.create.grid-cta")));
                createLore.add(Cta.left(player, Strings.text(player, "sound.tunes-menu.create.studio-cta")));
                return MenuStack.of(Material.NOTE_BLOCK,
                        MiniText.mm("<#3DDC84>" + Strings.text(player, "sound.tunes-menu.create.title")), createLore);
            }, player -> SequencerMenu.openNewPreset(player, active(), this::reopen),
                    player -> SoundStudioMenu.openNewPreset(player, active(), this::reopen)));
        }

        if (back != null) {
            reg(size.bottomCenter() - 1, SoundUi.back("Back", back));
        }
        reg(size.bottomCenter(), SoundUi.close());
    }

    private ChestButton tuneButton(String name) {
        Tune tune = tuneOf(active(), name);
        return new ViewerButton(player -> {
            Lore lore = new Lore();
            lore.add(Strings.text(player, "sound.tunes-menu.tune.duration", "count", tune.steps.size(), "duration", seconds(tune.durationTicks())));
            lore.addEmpty();
            lore.add(Cta.click(player, Strings.text(player, "sound.tunes-menu.tune.manage-cta")));
            return MenuStack.of(Material.JUKEBOX, MiniText.mm("<" + C_NAME + ">" + name), lore);
        }, player -> {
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
        return new ViewerButton(player -> {
            Lore lore = new Lore();
            lore.add(Strings.text(player, "sound.tunes-menu.library.showing", "library", active().label()));
            if (switchable) {
                lore.addEmpty();
                lore.add(Cta.click(player, Strings.text(player, "sound.tunes-menu.library.switch-cta")));
            }
            return MenuStack.of(active().icon(), MiniText.mm("<" + C_NAME + ">" + Strings.text(player,
                    "sound.tunes-menu.library.title", "library", active().label())), lore);
        }, player -> { if (switchable) new TunesMenu(libraries, activeLib + 1, back).display(player); });
    }

    private void reopen(Player player) {
        reload().display(player);
    }

    static Tune tuneOf(PresetLibrary library, String name) {
        List<ActionInstance> body = library.get(name);
        return (body != null && !body.isEmpty()) ? TuneActions.fromAction(body.get(0)) : new Tune();
    }

    private static String seconds(int ticks) {
        return (Math.round(ticks / 20.0 * 10.0) / 10.0) + "s";
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
