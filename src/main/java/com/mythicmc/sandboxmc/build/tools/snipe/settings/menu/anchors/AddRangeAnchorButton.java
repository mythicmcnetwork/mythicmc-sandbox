package com.mythicmc.sandboxmc.build.tools.snipe.settings.menu.anchors;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.signui.input.SignUXNumberInput;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.tools.snipe.settings.SnipePlayerStorage;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.List;


public class AddRangeAnchorButton implements ChestButton {
    private final RangeAnchorsMenu menu;

    public AddRangeAnchorButton(RangeAnchorsMenu menu) {
        this.menu = menu;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);

        double min = 0.0;
        double max = SnipePlayerStorage.MAX_RANGE;

        new SignUXNumberInput().bounds(min, max).display(player.getPlayer(), Strings.text("build.tools.snipe.settings.menu.anchors.add-range-anchor-button.prompt"), range -> {
            SnipePlayerStorage snipeStorage = player.getCreativeStorage().getSnipe();
            List<Double> anchors = snipeStorage.getRangeAnchors();
            anchors.add(range);
            snipeStorage.setRangeAnchors(anchors);

            player.playSound(SoundEvent.ENTITY_VILLAGER_WORK_MASON, Pitch.rng(1.5, 0.15));
            menu.reload().display(player.getPlayer());
        });
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.tools.snipe.settings.menu.anchors.add-range-anchor-button.title"));

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.tools.snipe.settings.menu.anchors.add-range-anchor-button.description"));
        lore.addEmpty();
        lore.add(Strings.text("build.tools.snipe.settings.menu.anchors.add-range-anchor-button.cta"));

        return MenuStack.of(Material.OAK_SIGN, name, lore);
    }
}
