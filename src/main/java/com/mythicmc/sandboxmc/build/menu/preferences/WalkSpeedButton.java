package com.mythicmc.sandboxmc.build.menu.preferences;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.signui.input.SignUXNumberInput;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.preferences.FlySpeedCommand;
import com.mythicmc.sandboxmc.build.commands.preferences.WalkSpeedCommand;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.attribute.Attribute;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;

import static com.mythicmc.sandboxmc.build.commands.preferences.FlySpeedCommand.toFmtSpeed;

public class WalkSpeedButton implements ChestButton {
    public static final String ICON = "\uD83D\uDEB6"; // 🚶

    private final int slot;

    public WalkSpeedButton(int slot) {
        this.slot = slot;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);

        if (!isWalkSpeedDefault(player) && click.isRightClick()) {
            WalkSpeedCommand.setWalkSpeed(player, WalkSpeedCommand.DEFAULT_WALK_SPEED);
            ChestMenuInv.rerenderButton(slot, player.getPlayer());
            return;
        }

        float min = WalkSpeedCommand.MIN_SPEED_DISPLAY;
        float max = WalkSpeedCommand.MAX_SPEED_DISPLAY;

        String[] displayLines = SignUX.inputLines(Strings.text("build.menu.preferences.walk-speed-button.sign-prompt"), min, max, NumberFmt.NO_DECIMAL);
        SignUX.display(player.getPlayer(), displayLines, new SignUXNumberInput().bounds(min, max).build(player.getPlayer(), speedInput -> {
            float speed = FlySpeedCommand.fromFmtSpeed(speedInput.floatValue());
            WalkSpeedCommand.setWalkSpeed(player, speed);
        }));
    }

    @Override
    public ItemStack renderButton(Player p) {
        BuildPlayer player = BuildPlayer.of(p);

        Component name = MiniText.mm("<gold>" + String.valueOf(ICON) + Strings.text("build.menu.preferences.walk-speed-button.title"));

        List<Component> lore = new ArrayList<>();
        lore.add(ToolDataType.PLAYER_BOUND.getLoreSubtitle());
        lore.add(MiniText.mm("<cmd>" + String.valueOf(WalkSpeedCommand.LABEL)));
        lore.add(Component.empty());

        lore.addAll(MiniText.wrap(Strings.text("build.menu.preferences.walk-speed-button.lore.body")));
        lore.add(Component.empty());
        lore.addAll(MiniText.wrap(Strings.text("build.menu.preferences.walk-speed-button.lore.base-note")));
        lore.add(Component.empty());

        float baseSpeed = player.getCreativeStorage().getWalkSpeed();
        lore.add(MiniText.mm(Strings.text("build.menu.preferences.walk-speed-button.lore.your-speed", "speed", toFmtSpeed(baseSpeed))));
        if (WalkSpeedCommand.DEFAULT_WALK_SPEED == baseSpeed) {
            lore.add(Component.empty());
            lore.add(MiniText.mm(Strings.text("build.menu.preferences.walk-speed-button.lore.click-edit")));
        } else {
            lore.addAll(MiniText.wrap(Strings.text("build.menu.preferences.walk-speed-button.lore.default", "speed", toFmtSpeed(WalkSpeedCommand.DEFAULT_WALK_SPEED))));
            if (baseSpeed <= WalkSpeedCommand.DEFAULT_WALK_SPEED / 2) {
                lore.add(Component.empty());
                lore.add(MiniText.mm(Strings.text("build.menu.preferences.walk-speed-button.lore.turtles")));
            }

            lore.add(Component.empty());
            lore.add(MiniText.mm(Strings.text("build.menu.preferences.walk-speed-button.lore.click-reset")));
            lore.add(MiniText.mm(Strings.text("build.menu.preferences.walk-speed-button.lore.click-edit-alt")));
        }

        return MenuStack.of(Material.LEATHER_BOOTS).name(name).lore(lore).build();
    }

    private boolean isWalkSpeedDefault(BuildPlayer player) {
        return player.getAttributeValue(Attribute.MOVEMENT_SPEED) == WalkSpeedCommand.DEFAULT_WALK_SPEED;
    }
}
