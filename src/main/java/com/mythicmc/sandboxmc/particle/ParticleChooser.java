package com.mythicmc.sandboxmc.particle;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.menu.CloseButton;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.preset.PresetLibrary;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.particle.ParticleSpecPicker.Entry;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The one place an effect is chosen for a {@code particle} param: a saved particle, a built-in preset, or composed in
 * the Studio. The result goes to {@code onChosen}; Back goes to {@code back}.
 */
public final class ParticleChooser extends ChestMenu {

    private static final int SLOT_SAVED = 11;
    private static final int SLOT_PRESET = 13;
    private static final int SLOT_CREATE = 15;

    private final House house;
    private final ParticleSpec current;
    private final List<Entry> saved;
    private final Consumer<ParticleSpec> onChosen;
    private final Consumer<Player> back;

    private ParticleChooser(House house, ParticleSpec current, List<Entry> saved,
                            Consumer<ParticleSpec> onChosen, Consumer<Player> back) {
        super(Strings.text("particle.particle-chooser.title"), ChestSize.FOUR);
        this.house = house;
        this.current = current;
        this.saved = saved;
        this.onChosen = onChosen;
        this.back = back;
    }

    public static void open(Player player, House house, ParticleSpec current,
                            Consumer<ParticleSpec> onChosen, Consumer<Player> back) {
        new ParticleChooser(house, current, savedEntries(player, house), onChosen, back).display(player);
    }

    private void reopen(Player player) {
        // Recompute: the Studio's Save may have added one since opening.
        new ParticleChooser(house, current, savedEntries(player, house), onChosen, back).display(player);
    }

    @Override
    protected void registerButtons() {
        Lore savedLore = new Lore();
        savedLore.wrap(Strings.text("particle.particle-chooser.saved.lore"));
        savedLore.addEmpty();
        savedLore.add(Strings.text("particle.particle-chooser.saved.count", "count", saved.size()));
        savedLore.addEmpty();
        savedLore.add(Strings.text("particle.particle-chooser.saved.cta"));
        reg(SLOT_SAVED, new ClickTile(
                MenuStack.of(Material.CHEST, MiniText.mm(Strings.text("particle.particle-chooser.saved.name")), savedLore),
                this::openSaved));

        Lore presetLore = new Lore();
        presetLore.wrap(Strings.text("particle.particle-chooser.preset.lore"));
        presetLore.addEmpty();
        presetLore.add(Strings.text("particle.particle-chooser.preset.cta"));
        reg(SLOT_PRESET, new ClickTile(
                MenuStack.of(Material.FIREWORK_STAR, MiniText.mm(Strings.text("particle.particle-chooser.preset.name")), presetLore),
                this::openPresets));

        Lore createLore = new Lore();
        createLore.wrap(Strings.text("particle.particle-chooser.create.lore"));
        createLore.addEmpty();
        createLore.add(Strings.text("particle.particle-chooser.create.cta"));
        reg(SLOT_CREATE, new ClickTile(
                MenuStack.of(Material.BLAZE_ROD, MiniText.mm(Strings.text("particle.particle-chooser.create.name")), createLore),
                this::createNew));

        reg(size.bottomCenter() - 1, ClickTile.back(Strings.text("particle.particle-chooser.back-label"), back));
        reg(size.bottomCenter(), new CloseButton());
    }

    private void openSaved(Player player) {
        new ParticleSpecPicker(Strings.text("particle.particle-chooser.open-saved.title"), saved, onChosen, this::reopen).display(player);
    }

    private void openPresets(Player player) {
        new ParticleSpecPicker(Strings.text("particle.particle-chooser.open-presets.title"), catalogEntries(), onChosen, this::reopen).display(player);
    }

    private void createNew(Player player) {
        ParticleStudioMenu.openForChooser(player, current, onChosen, this::reopen);
    }

    private static List<Entry> savedEntries(Player player, House house) {
        List<Entry> out = new ArrayList<>();
        for (PresetLibrary library : SandboxServices.presets().librariesFor(player, house)) {
            for (String name : library.names()) {
                List<ActionInstance> body = library.get(name);
                if (ParticleSpecActions.isParticlePreset(body)) {
                    out.add(new Entry(name, ParticleSpecActions.fromAction(body.get(0))));
                }
            }
        }
        return out;
    }

    private static List<Entry> catalogEntries() {
        List<Entry> out = new ArrayList<>();
        for (ParticleEffect effect : ParticleCatalog.effects()) {
            out.add(new Entry(effect.displayName(), effect.spec().copy()));
        }
        return out;
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("particle.particle-chooser.button.name"));

        Lore lore = new Lore();
        lore.addEmpty();
        lore.wrap(Strings.text("particle.particle-chooser.button.lore"));
        lore.addEmpty();
        lore.add(Strings.text("particle.particle-chooser.button.cta"));

        return MenuStack.of(Material.FIREWORK_STAR, name, lore);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
