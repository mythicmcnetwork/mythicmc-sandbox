package com.mythicmc.sandboxmc.build.menu.patterns;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.menu.util.CreativeConsumer;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.impl.PassthroughPattern;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;


public class SelectAirButton implements ChestButton {
    private final CreativeConsumer<CreativePattern> onSelect;

    private boolean offerPassthrough = false;

    public SelectAirButton(CreativeConsumer<CreativePattern> onSelect) {
        this.onSelect = onSelect;
    }

    public static SelectAirButton selectBlock(CreativeConsumer<Block> onSelect) {
        return new SelectAirButton((player, pattern) -> {
            if (pattern instanceof SingleBlockPattern single) {
                onSelect.accept(player, single.getBlock());
            }
        });
    }

    public SelectAirButton offerPassthrough() {
        this.offerPassthrough = true;
        return this;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);

        if (offerPassthrough && click.isRightClick()) {
            onSelect.accept(player, new PassthroughPattern());
        } else {
            onSelect.accept(player, new SingleBlockPattern(Block.AIR));
        }
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.menu.patterns.select-air-button.title"));

        Lore lore = new Lore();
        lore.add(MiniText.mm(Strings.text("build.menu.patterns.select-air-button.lore.id", "id", Block.AIR.key().value())));
        lore.addEmpty();
        lore.wrap(Strings.text("build.menu.patterns.select-air-button.lore.description"));
        lore.addEmpty();

        if (offerPassthrough) {
            lore.add(Strings.text("build.menu.patterns.select-air-button.lore.passthrough"));
            lore.add(Strings.text("build.menu.patterns.select-air-button.lore.pick-left"));
        } else {
            lore.add(Strings.text("build.menu.patterns.select-air-button.lore.pick"));
        }

        return MenuStack.of(Material.MILK_BUCKET, name, lore);
    }
}
