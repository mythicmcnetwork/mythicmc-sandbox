package com.mythicmc.sandboxmc.particle;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** A paginated grid of ready-made effects that hands the picked {@link ParticleSpec} back; never mutates a library. */
public final class ParticleSpecPicker extends ChestMenu {
    private static final String NAME = "#FF8A3D";

    public record Entry(String name, ParticleSpec spec) {}

    private final List<Entry> entries;
    private final Consumer<ParticleSpec> onPick;
    private final Consumer<Player> back;

    private final MenuList<Entry> menuList;

    public ParticleSpecPicker(String title, List<Entry> entries,
                              Consumer<ParticleSpec> onPick, Consumer<Player> back) {
        super(title);
        this.entries = entries;
        this.onPick = onPick;
        this.back = back;
        this.menuList = new MenuList<Entry>(this, ChestLayouts.INSIDE,
                entry -> new ClickTile(tile(entry), p -> onPick.accept(entry.spec().copy())))
                .withSearch(Entry::name);
    }

    private ItemStack tile(Entry entry) {
        ParticleSpec spec = entry.spec();
        String shape = spec.shapeEnum().displayName().toLowerCase(Locale.ROOT);
        Lore lore = new Lore();
        lore.wrap(Strings.text("particle.particle-spec-picker.tile.lore", "shape", shape,
                "particle", ParticleTypePicker.prettyName(spec.particle)));
        lore.addEmpty();
        lore.add(Strings.text("particle.particle-spec-picker.tile.cta"));
        return MenuStack.of(ParticleIcons.iconFor(spec.particle), MiniText.mm("<" + NAME + ">" + entry.name()), lore);
    }

    @Override
    protected void registerButtons() {
        menuList.distribute(entries, this::reg);
        reg(size.bottomCenter(), ClickTile.back(Strings.text("particle.particle-spec-picker.back-label"), back));
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
