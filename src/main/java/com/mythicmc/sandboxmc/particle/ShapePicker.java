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
import net.minestom.server.sound.SoundEvent;

import java.util.List;
import java.util.function.Consumer;

/** A grid of every {@link ParticleShape}; a pick writes it onto the editing spec and returns to the studio. */
public final class ShapePicker extends ChestMenu {

    private final ParticleSpec spec;
    private final Consumer<Player> back;

    private final MenuList<ParticleShape> menuList;

    public ShapePicker(ParticleSpec spec, Consumer<Player> back) {
        super(Strings.text("particle.shape-picker.title"));
        this.spec = spec;
        this.back = back;
        this.menuList = new MenuList<ParticleShape>(this, ChestLayouts.INSIDE,
                shape -> new ClickTile(tile(shape), p -> pick(p, shape)));
    }

    private ItemStack tile(ParticleShape shape) {
        boolean current = shape == spec.shapeEnum();
        Lore lore = new Lore();
        lore.wrap("<gray>" + shape.description());
        lore.addEmpty();
        lore.add(current ? Strings.text("particle.shape-picker.lore.selected")
                : Strings.text("particle.shape-picker.lore.select"));
        ItemBuilder2 builder = MenuStack.of(shape.icon())
                .name(MiniText.mm("<white>" + shape.displayName()))
                .lore(lore);
        if (current) {
            builder.glowing();
        }
        return builder.build();
    }

    private void pick(Player player, ParticleShape shape) {
        spec.shape = shape.name();
        BuildPlayer.of(player).playSound(SoundEvent.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, Pitch.base(1.0).addRand(0.1));
        back.accept(player);
    }

    @Override
    protected void registerButtons() {
        menuList.distribute(List.of(ParticleShape.values()), this::reg);
        reg(size.bottomCenter(), ClickTile.back(Strings.text("particle.shape-picker.back-label"), back));
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
