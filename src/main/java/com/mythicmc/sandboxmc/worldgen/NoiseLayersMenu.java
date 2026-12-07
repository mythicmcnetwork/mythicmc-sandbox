package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorStore;
import com.mythicmc.sandboxmc.worldgen.gen.NoiseConfig;
import com.mythicmc.sandboxmc.worldgen.gen.NoiseLayer;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;
import java.util.Locale;
import java.util.function.Function;

public final class NoiseLayersMenu extends GeneratorEditorMenu {

    /** The generator's noise channels, with the tile each sits on. */
    enum Channel {
        CONTINENTALNESS("#7be05d", 10, n -> n.continentalness),
        EROSION("#c79a6b", 11, n -> n.erosion),
        WEIRDNESS("#c792ea", 12, n -> n.weirdness),
        TEMPERATURE("#F55C5C", 13, n -> n.temperature),
        HUMIDITY("#54e0a0", 19, n -> n.humidity),
        DETAIL("#54b4f0", 20, n -> n.detail);

        final String color;
        final int slot;
        final Function<NoiseConfig, NoiseLayer> layer;

        Channel(String color, int slot, Function<NoiseConfig, NoiseLayer> layer) {
            this.color = color;
            this.slot = slot;
            this.layer = layer;
        }

        String label() {
            return Strings.text("worldgen.noise-layers-menu.name." + name().toLowerCase(Locale.ROOT));
        }
    }

    public NoiseLayersMenu(GeneratorStore store, WorldStore worlds, String genId) {
        super(Strings.text("worldgen.noise-layers-menu.title"), store, worlds, genId);
        for (Channel channel : Channel.values()) {
            NoiseLayer layer = channel.layer.apply(gen.noise);
            tile(channel.slot, Material.NOTE_BLOCK, channel.color, channel.label(),
                    List.of(Style.LORE + Strings.text("worldgen.noise-layers-menu.octaves", "count", layer.octaves),
                            Style.LORE + Strings.text("worldgen.noise-layers-menu.amplitude", "value", layer.amplitude)),
                    Strings.text("worldgen.noise-layers-menu.edit"),
                    p -> { Sounds.click(p); new NoiseLayerMenu(store, worlds, genId, channel).open(p); });
        }
        nav(Strings.text("worldgen.noise-layers-menu.back"), Strings.text("worldgen.noise-layers-menu.close"),
                p -> new GeneratorMenu(store, worlds, genId).open(p));
    }

    @Override
    protected void reopen(Player player) {
        new NoiseLayersMenu(store, worlds, genId).open(player);
    }
}
