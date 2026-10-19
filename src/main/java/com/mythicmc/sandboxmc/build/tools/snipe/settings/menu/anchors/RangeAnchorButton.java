package com.mythicmc.sandboxmc.build.tools.snipe.settings.menu.anchors;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.signui.input.SignUXNumberInput;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.tools.snipe.settings.SnipePlayerStorage;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.Arrays;
import java.util.List;


public class RangeAnchorButton implements ChestButton {
    private final ChestMenu menu;
    private final int index;
    private final double range;

    public RangeAnchorButton(ChestMenu menu, int index, double range) {
        this.menu = menu;
        this.index = index;
        this.range = range;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);

        if (click.isRightClick()) {
            handleRemove(player);
        } else {
            handleEdit(player);
        }
    }

    private void handleRemove(BuildPlayer player) {
        SnipePlayerStorage snipeStorage = player.getCreativeStorage().getSnipe();
        List<Double> anchors = snipeStorage.getRangeAnchors();
        if (anchors.size() <= 1) {
            player.playSound(SoundEvent.ENTITY_VILLAGER_NO, 0.9);
            return;
        }

        player.playSound(SoundEvent.ENTITY_VILLAGER_WORK_MASON, 0.5);
        anchors.remove(range);
        snipeStorage.setRangeAnchors(anchors);
        menu.reload().display(player.getPlayer());
    }

    private void handleEdit(BuildPlayer player) {
        double min = 0.0;
        double max = SnipePlayerStorage.MAX_RANGE;

        new SignUXNumberInput().bounds(min, max).display(player.getPlayer(), Strings.text("build.tools.snipe.settings.menu.anchors.range-anchor-button.prompt"), updatedRange -> {
            SnipePlayerStorage snipeStorage = player.getCreativeStorage().getSnipe();
            List<Double> anchors = snipeStorage.getRangeAnchors();
            anchors.remove(this.range);
            anchors.add(updatedRange);
            snipeStorage.setRangeAnchors(anchors);

            player.playSound(SoundEvent.ENTITY_VILLAGER_WORK_MASON, 1.3);
            menu.reload().display(player.getPlayer());
        });
    }

    @Override
    public ItemStack renderButton(Player p) {
        BuildPlayer player = BuildPlayer.of(p);

        SnipePlayerStorage snipeStorage = player.getCreativeStorage().getSnipe();
        List<Double> anchors = snipeStorage.getRangeAnchors();

        Component name = MiniText.mm(Strings.text("build.tools.snipe.settings.menu.anchors.range-anchor-button.name", "range", NumberFmt.NO_DECIMAL.format(range)));

        Lore lore = new Lore();
        if (anchors.size() <= 1) {
            lore.wrap(Strings.text("build.tools.snipe.settings.menu.anchors.range-anchor-button.lore-single"));
            lore.addEmpty();
            lore.add(Strings.text("build.tools.snipe.settings.menu.anchors.range-anchor-button.edit-cta"));
        } else {
            lore.wrap(Strings.text("build.tools.snipe.settings.menu.anchors.range-anchor-button.lore-multi"));
            lore.addEmpty();
            lore.add(Strings.text("build.tools.snipe.settings.menu.anchors.range-anchor-button.remove-cta"));
            lore.add(Strings.text("build.tools.snipe.settings.menu.anchors.range-anchor-button.edit-cta"));
        }

        Material icon = ICONS.get(index);

        return MenuStack.of(icon, name, lore);
    }

    public static final List<Material> ICONS = Arrays.asList(
            Material.BLUE_TERRACOTTA,
            Material.LIGHT_BLUE_TERRACOTTA,
            Material.CYAN_TERRACOTTA,
            Material.GREEN_TERRACOTTA,
            Material.LIME_TERRACOTTA,
            Material.YELLOW_TERRACOTTA,
            Material.ORANGE_TERRACOTTA,
            Material.RED_TERRACOTTA
    );
}
