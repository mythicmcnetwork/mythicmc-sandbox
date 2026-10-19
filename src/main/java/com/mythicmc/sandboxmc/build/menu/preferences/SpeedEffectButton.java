package com.mythicmc.sandboxmc.build.menu.preferences;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.preferences.SpeedEffectCommand;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.potion.PotionEffect;

import java.util.ArrayList;
import java.util.List;


public class SpeedEffectButton implements ChestButton {
    public static final String ICON = "\uD83C\uDFC3"; // 🏃

    private final int slot;

    public SpeedEffectButton(int slot) {
        this.slot = slot;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);

        int amplifier = player.getPlayer().getEffectLevel(PotionEffect.SPEED);
        amplifier += click.isRightClick() ? -1 : 1;
        if (amplifier > SpeedEffectCommand.MAX) {
            amplifier = -1;
        } else if (amplifier <= -2) {
            amplifier = SpeedEffectCommand.MAX;
        }

        SpeedEffectCommand.setSpeedEffect(player, amplifier);
        ChestMenuInv.rerenderButton(slot, player.getPlayer());
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm("<blue>" + String.valueOf(ICON) + Strings.text("build.menu.preferences.speed-effect-button.title"));

        List<Component> lore = new ArrayList<>();
        lore.add(ToolDataType.PLAYER_BOUND.getLoreSubtitle());
        lore.add(MiniText.mm(Strings.text("build.menu.preferences.speed-effect-button.lore.command", "label", SpeedEffectCommand.LABEL)));
        lore.add(Component.empty());

        lore.addAll(MiniText.wrap(Strings.text("build.menu.preferences.speed-effect-button.lore.body")));
        lore.add(Component.empty());

        int amplifier = player.getEffectLevel(PotionEffect.SPEED);
        if (amplifier < 0) {
            lore.add(MiniText.mm(Strings.text("build.menu.preferences.speed-effect-button.lore.no-speed")));
            lore.add(Component.empty());
            lore.add(MiniText.mm(Strings.text("build.menu.preferences.speed-effect-button.lore.click-plus")));
        } else {
            lore.add(MiniText.mm(Strings.text("build.menu.preferences.speed-effect-button.lore.amplifier", "amplifier", amplifier)));
            if (amplifier == 0) {
                lore.add(MiniText.mm(Strings.text("build.menu.preferences.speed-effect-button.lore.speed-one-hint")));
            }
            lore.add(Component.empty());

            lore.add(MiniText.mm(Strings.text("build.menu.preferences.speed-effect-button.lore.click-minus")));
            lore.add(MiniText.mm(Strings.text("build.menu.preferences.speed-effect-button.lore.click-plus-alt")));
        }

        return MenuStack.of(Material.DIAMOND_BOOTS).name(name).lore(lore).build();
    }
}
