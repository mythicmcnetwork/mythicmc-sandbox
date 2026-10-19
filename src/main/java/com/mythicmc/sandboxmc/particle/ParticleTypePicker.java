package com.mythicmc.sandboxmc.particle;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.particle.Particle;
import net.minestom.server.sound.SoundEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Searchable, paginated browser over the whole Particle registry; a pick writes the key onto the editing spec and
 * returns via {@code back}.
 */
public final class ParticleTypePicker extends ChestMenu {

    private final ParticleSpec spec;
    private final Consumer<Player> back;

    private final MenuList<Particle> menuList;

    public ParticleTypePicker(ParticleSpec spec, Consumer<Player> back) {
        super(Strings.text("particle.particle-type-picker.title"));
        this.spec = spec;
        this.back = back;
        this.menuList = new MenuList<Particle>(this, ChestLayouts.INSIDE,
                particle -> new ClickTile(tile(particle), p -> pick(p, particle)))
                .withSearch(particle -> prettyName(particle.key().asString()));
    }

    private ItemStack tile(Particle particle) {
        boolean dust = particle instanceof Particle.Dust;
        boolean current = particle.key().asString().equals(spec.particle);
        Lore lore = new Lore();
        if (dust) {
            lore.wrap(Strings.text("particle.particle-type-picker.lore.colourable"));
            lore.addEmpty();
        }
        lore.add(current ? Strings.text("particle.particle-type-picker.lore.selected")
                : Strings.text("particle.particle-type-picker.lore.select"));
        ItemBuilder2 builder = MenuStack.of(ParticleIcons.iconFor(particle))
                .name(MiniText.mm("<white>" + prettyName(particle.key().asString())))
                .lore(lore);
        if (current) {
            builder.glowing();
        }
        return builder.build();
    }

    private void pick(Player player, Particle particle) {
        spec.particle = particle.key().asString();
        if (!(particle instanceof Particle.Dust)) {
            spec.colored = false;
        }
        BuildPlayer.of(player).playSound(SoundEvent.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, Pitch.base(1.0).addRand(0.1));
        back.accept(player);
    }

    @Override
    protected void registerButtons() {
        menuList.distribute(allParticles(), this::reg);
        reg(size.bottomCenter(), ClickTile.back(Strings.text("particle.particle-type-picker.back-label"), back));
    }

    private static List<Particle> allParticles() {
        return new ArrayList<>(Particle.values());
    }

    public static String prettyName(String key) {
        if (key == null) {
            return "";
        }
        int colon = key.indexOf(':');
        String path = colon >= 0 ? key.substring(colon + 1) : key;
        String[] words = path.replace('_', ' ').trim().split(" ");
        StringBuilder out = new StringBuilder();
        for (String w : words) {
            if (w.isEmpty()) {
                continue;
            }
            if (out.length() > 0) {
                out.append(' ');
            }
            out.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        }
        return out.toString();
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
