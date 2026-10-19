package com.mythicmc.sandboxmc.particle;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.builtin.StaticButton;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.preset.PresetLibrary;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * The Particle Studio as a list: saved particle effects across the libraries the player can use (house and personal)
 * via a tab. A particle preset is a preset whose body is one particle-tagged action; this list filters to those and
 * edits them in {@link ParticleStudioMenu}.
 */
public final class ParticlePresetsMenu extends ChestMenu {
    public static final String ICON = "✦";
    private static final String NAME = "#FF8A3D";
    private static final int SLOT_TAB = 4;

    private final List<PresetLibrary> libraries;
    private final int activeLib;
    private final Consumer<Player> back;

    private final MenuList<String> menuList;

    public ParticlePresetsMenu(List<PresetLibrary> libraries, int activeLib, Consumer<Player> back) {
        super(Strings.text("particle.particle-presets-menu.title"));
        this.libraries = libraries;
        this.activeLib = clamp(libraries, activeLib);
        this.back = back;
        this.menuList = new MenuList<String>(this, ChestLayouts.INSIDE,
                name -> new ClickTile(presetTile(name), p -> openPreset(p, name)));
    }

    public static void open(Player player, Consumer<Player> back) {
        House house = SandboxServices.editableHouse(player, Capability.SCRIPTING);
        List<PresetLibrary> libs = SandboxServices.presets().librariesFor(player, house);
        new ParticlePresetsMenu(libs, 0, back).display(player);
    }

    public static void openFor(Player player) {
        if (SandboxServices.editableHouse(player, Capability.OPEN_MENU) == null) {
            Sounds.fail(player);
            return;
        }
        open(player, ParticlesMenu::openFor);
    }

    private PresetLibrary active() {
        return libraries.get(activeLib);
    }

    private static int clamp(List<PresetLibrary> libs, int idx) {
        return libs.isEmpty() ? 0 : Math.floorMod(idx, libs.size());
    }

    @Override
    protected void registerButtons() {
        if (!libraries.isEmpty()) {
            menuList.distribute(particleNames(active()), this::reg);

            Lore createLore = new Lore();
            createLore.wrap(Strings.text("particle.particle-presets-menu.create.lore"));
            createLore.addEmpty();
            createLore.add(Strings.text("particle.particle-presets-menu.create.cta"));
            reg(size.bottomCenter() + 1, new ClickTile(
                    MenuStack.of(Material.NETHER_STAR, MiniText.mm(Strings.text("particle.particle-presets-menu.create.name")), createLore),
                    p -> ParticleStudioMenu.openNewPreset(p, active(), this::reopen)));

            if (libraries.size() > 1) {
                reg(SLOT_TAB, new ClickTile(tabItem(true), this::cycleTab));
            } else {
                reg(SLOT_TAB, new StaticButton(tabItem(false)));
            }
        }

        if (back != null) {
            reg(size.bottomCenter(), ClickTile.back(Strings.text("particle.particle-presets-menu.back-label"), back));
        }
    }

    private ItemStack presetTile(String name) {
        ParticleSpec spec = specOf(active(), name);
        String shape = spec.shapeEnum().displayName().toLowerCase(Locale.ROOT);
        Lore lore = new Lore();
        lore.wrap(Strings.text("particle.particle-presets-menu.preset-tile.lore", "shape", shape,
                "particle", ParticleTypePicker.prettyName(spec.particle)));
        lore.addEmpty();
        lore.add(Strings.text("particle.particle-presets-menu.preset-tile.cta"));
        return MenuStack.of(ParticleIcons.iconFor(spec.particle), MiniText.mm("<" + NAME + ">" + name), lore);
    }

    private void openPreset(Player player, String name) {
        if (!active().exists(name)) {
            Sounds.fail(player);
            reopen(player);
            return;
        }
        new ParticlePresetMenu(active(), name, this::reopen).display(player);
    }

    private ItemStack tabItem(boolean switchable) {
        Lore lore = new Lore();
        lore.add(Strings.text("particle.particle-presets-menu.tab.showing", "label", active().label()));
        if (switchable) {
            lore.addEmpty();
            lore.add(Strings.text("particle.particle-presets-menu.tab.switch-cta"));
        }
        return MenuStack.of(active().icon(),
                MiniText.mm("<" + NAME + ">" + Strings.text("particle.particle-presets-menu.tab.name", "label", active().label())), lore);
    }

    private void cycleTab(Player player) {
        new ParticlePresetsMenu(libraries, activeLib + 1, back).display(player);
    }

    private void reopen(Player player) {
        reload().display(player);
    }

    private static List<String> particleNames(PresetLibrary lib) {
        List<String> out = new ArrayList<>();
        for (String name : lib.names()) {
            if (ParticleSpecActions.isParticlePreset(lib.get(name))) {
                out.add(name);
            }
        }
        return out;
    }

    static ParticleSpec specOf(PresetLibrary library, String name) {
        List<ActionInstance> body = library.get(name);
        return (body != null && !body.isEmpty()) ? ParticleSpecActions.fromAction(body.get(0)) : new ParticleSpec();
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("particle.particle-presets-menu.button.name", "icon", ICON));

        Lore lore = new Lore();
        lore.addEmpty();
        lore.wrap(Strings.text("particle.particle-presets-menu.button.lore"));
        lore.addEmpty();
        lore.add(Strings.text("particle.particle-presets-menu.button.cta"));

        return MenuStack.of(Material.NETHER_STAR, name, lore);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
