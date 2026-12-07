package com.mythicmc.sandboxmc.particle;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.builtin.StaticButton;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.preset.PresetLibrary;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.List;
import java.util.Locale;

/**
 * Saved particle effects (presets whose body is one particle action) across the libraries the player can use,
 * one tab per library; each opens in {@link ParticlePresetMenu}.
 */
public final class ParticlePresetsMenu extends ChestMenu {
    private static final String K = "particle.particle-presets-menu.";
    private static final String NAME = "#FF8A3D";

    private final List<PresetLibrary> libraries;
    private final int activeLib;
    private final MenuList<String> menuList;

    private ParticlePresetsMenu(List<PresetLibrary> libraries, int activeLib) {
        super(Strings.text(K + "title"));
        this.libraries = libraries;
        this.activeLib = libraries.isEmpty() ? 0 : Math.floorMod(activeLib, libraries.size());
        this.menuList = new MenuList<String>(this, ChestLayouts.INSIDE,
                name -> new ClickTile(presetTile(name), p -> openPreset(p, name)));
    }

    public static void openFor(Player player) {
        if (SandboxServices.editableHouse(player, Capability.OPEN_MENU) == null) {
            Sounds.fail(player);
            return;
        }
        List<PresetLibrary> libraries = SandboxServices.presets()
                .librariesFor(player, SandboxServices.editableHouse(player, Capability.SCRIPTING));
        new ParticlePresetsMenu(libraries, 0).display(player);
    }

    private PresetLibrary active() {
        return libraries.get(activeLib);
    }

    @Override
    protected void registerButtons() {
        if (!libraries.isEmpty()) {
            List<String> names = active().names().stream()
                    .filter(name -> ParticleSpecActions.isParticlePreset(active().get(name))).toList();
            menuList.distribute(names, this::reg);
            reg(size.bottomCenter() + 1, ClickTile.of(Material.NETHER_STAR, K + "create",
                    p -> ParticleStudioMenu.openNewPreset(p, active(), this::reopen)));
            boolean switchable = libraries.size() > 1;
            Lore lore = new Lore().add(Strings.text(K + "tab.showing", "label", active().label()));
            if (switchable) {
                lore.addEmpty().add(Strings.text(K + "tab.switch-cta"));
            }
            ItemStack tab = MenuStack.of(active().icon(),
                    MiniText.mm("<" + NAME + ">" + Strings.text(K + "tab.name", "label", active().label())), lore);
            reg(4, switchable ? new ClickTile(tab, p -> new ParticlePresetsMenu(libraries, activeLib + 1).display(p))
                    : new StaticButton(tab));
        }
        reg(size.bottomCenter(), ClickTile.back(Strings.text(K + "back-label"), ParticlesMenu::openFor));
    }

    private ItemStack presetTile(String name) {
        ParticleSpec spec = specOf(active(), name);
        String lore = Strings.text(K + "preset-tile.lore", "shape", spec.shapeEnum().displayName().toLowerCase(Locale.ROOT),
                "particle", ParticleTypePicker.prettyName(spec.particle));
        return ClickTile.of(ParticleIcons.iconFor(spec.particle), "<" + NAME + ">" + name, lore,
                Strings.text(K + "preset-tile.cta"), null).item();
    }

    private void openPreset(Player player, String name) {
        if (!active().exists(name)) {
            Sounds.fail(player);
            reopen(player);
            return;
        }
        new ParticlePresetMenu(active(), name, this::reopen).display(player);
    }

    private void reopen(Player player) {
        reload().display(player);
    }

    static ParticleSpec specOf(PresetLibrary library, String name) {
        List<ActionInstance> body = library.get(name);
        return body != null && !body.isEmpty() ? ParticleSpecActions.fromAction(body.getFirst()) : new ParticleSpec();
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
