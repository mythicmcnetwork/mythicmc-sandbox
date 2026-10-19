package com.mythicmc.sandboxmc.build.patterns.impl.gradient.menu;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.patterns.impl.gradient.GradientPattern;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

public class AddGradientBlockButton implements ChestButton {
    private final GradientPatternMenu menu;

    public AddGradientBlockButton(GradientPatternMenu menu) {
        this.menu = menu;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);
        GradientPattern gradient = menu.getPattern();
        if (!gradient.canAddBlock()) {
            return;
        }

        menu.updateAndDisplay(player, gradient.withOneMoreBlock());
        player.playSound(SoundEvent.BLOCK_BAMBOO_WOOD_PLACE, Pitch.rng(1.4, 0.1), 0.7);
    }

    @Override
    public ItemStack renderButton(Player p) {
        GradientPattern gradient = menu.getPattern();

        Component name = MiniText.mm(Strings.text("build.patterns.impl.gradient.menu.add-gradient-block-button.title"));

        Lore lore = new Lore();
        lore.add(MiniText.mm(Strings.text("build.patterns.impl.gradient.menu.add-gradient-block-button.usage",
                "count", gradient.stepCount(), "max", GradientPattern.MAX_STEPS)));
        lore.addEmpty();
        lore.wrap(Strings.text("build.patterns.impl.gradient.menu.add-gradient-block-button.hint"));
        lore.addEmpty();
        lore.add(Strings.text("build.patterns.impl.gradient.menu.add-gradient-block-button.click"));

        return MenuStack.of(Material.PALE_OAK_BUTTON).name(name).lore(lore).hideFlags().build();
    }
}
