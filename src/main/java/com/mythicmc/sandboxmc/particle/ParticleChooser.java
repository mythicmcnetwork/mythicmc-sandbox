package com.mythicmc.sandboxmc.particle;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.build.menu.CloseButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.preset.PresetLibrary;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.particle.ParticleSpecPicker.Entry;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Where an effect is chosen for a {@code particle} param: a saved particle, a built-in preset, or the Studio. */
public final class ParticleChooser extends ChestMenu {
    private static final String K = "particle.particle-chooser.";

    private final House house;
    private final ParticleSpec current;
    private final List<Entry> saved;
    private final Consumer<ParticleSpec> onChosen;
    private final Consumer<Player> back;

    private ParticleChooser(House house, ParticleSpec current, List<Entry> saved,
                            Consumer<ParticleSpec> onChosen, Consumer<Player> back) {
        super(Strings.text(K + "title"), ChestSize.FOUR);
        this.house = house;
        this.current = current;
        this.saved = saved;
        this.onChosen = onChosen;
        this.back = back;
    }

    /** Also the reopen path: the saved list is recomputed, since the Studio's Save may have added one. */
    public static void open(Player player, House house, ParticleSpec current,
                            Consumer<ParticleSpec> onChosen, Consumer<Player> back) {
        new ParticleChooser(house, current, savedEntries(player, house), onChosen, back).display(player);
    }

    private void reopen(Player player) {
        open(player, house, current, onChosen, back);
    }

    @Override
    protected void registerButtons() {
        Lore savedLore = new Lore().wrap(Strings.text(K + "saved.lore")).addEmpty()
                .add(Strings.text(K + "saved.count", "count", saved.size())).addEmpty().add(Strings.text(K + "saved.cta"));
        reg(11, new ClickTile(MenuStack.of(Material.CHEST, MiniText.mm(Strings.text(K + "saved.name")), savedLore),
                p -> new ParticleSpecPicker(Strings.text(K + "open-saved.title"), saved, onChosen, this::reopen).display(p)));
        reg(13, ClickTile.of(Material.FIREWORK_STAR, K + "preset", p -> new ParticleSpecPicker(
                Strings.text(K + "open-presets.title"), catalogEntries(), onChosen, this::reopen).display(p)));
        reg(15, ClickTile.of(Material.BLAZE_ROD, K + "create",
                p -> ParticleStudioMenu.openForChooser(p, current, onChosen, this::reopen)));
        reg(size.bottomCenter() - 1, ClickTile.back(Strings.text(K + "back-label"), back));
        reg(size.bottomCenter(), new CloseButton());
    }

    private static List<Entry> savedEntries(Player player, House house) {
        List<Entry> out = new ArrayList<>();
        for (PresetLibrary library : SandboxServices.presets().librariesFor(player, house)) {
            for (String name : library.names()) {
                List<ActionInstance> body = library.get(name);
                if (ParticleSpecActions.isParticlePreset(body)) {
                    out.add(new Entry(name, ParticleSpecActions.fromAction(body.getFirst())));
                }
            }
        }
        return out;
    }

    private static List<Entry> catalogEntries() {
        return ParticleCatalog.effects().stream().map(e -> new Entry(e.displayName(), e.spec().copy())).toList();
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
