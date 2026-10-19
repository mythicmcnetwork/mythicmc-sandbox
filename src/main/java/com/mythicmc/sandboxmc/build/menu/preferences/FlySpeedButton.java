package com.mythicmc.sandboxmc.build.menu.preferences;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.signui.input.SignUXNumberInput;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.preferences.FlySpeedCommand;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;

import static com.mythicmc.sandboxmc.build.commands.preferences.FlySpeedCommand.*;

public class FlySpeedButton implements ChestButton {
    public static final String ICON = "\uD83E\uDEB6"; // 🪶

    private final int slot;

    public FlySpeedButton(int slot) {
        this.slot = slot;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);

        if (!isFlySpeedDefault(player) && click.isRightClick()) {
            FlySpeedCommand.setFlySpeed(player, DEFAULT_FLY_SPEED);
            ChestMenuInv.rerenderButton(slot, player.getPlayer());
            return;
        }

        float min = MIN_SPEED_DISPLAY;
        float max = MAX_SPEED_DISPLAY;

        String[] displayLines = SignUX.inputLines(Strings.text("build.menu.preferences.fly-speed-button.sign-prompt"), min, max, NumberFmt.ONE_DECIMAL);
        SignUX.display(player.getPlayer(), displayLines, new SignUXNumberInput().bounds(min, max).build(player.getPlayer(), flySpeedInput -> {
            float speed = fromFmtSpeed(flySpeedInput.floatValue());
            FlySpeedCommand.setFlySpeed(player, speed);
        }));
    }

    private boolean isFlySpeedDefault(BuildPlayer player) {
        return player.getFlyingSpeed() == DEFAULT_FLY_SPEED;
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm("<yellow>" + String.valueOf(ICON) + Strings.text("build.menu.preferences.fly-speed-button.title"));

        List<Component> lore = new ArrayList<>();
        lore.add(ToolDataType.PLAYER_BOUND.getLoreSubtitle());
        lore.add(MiniText.mm("<cmd>" + String.valueOf(LABEL)));
        lore.add(Component.empty());

        lore.addAll(MiniText.wrap(Strings.text("build.menu.preferences.fly-speed-button.lore.question")));
        lore.add(Component.empty());

        float speed = player.getFlyingSpeed();
        lore.add(MiniText.mm(Strings.text("build.menu.preferences.fly-speed-button.lore.your-speed", "speed", toFmtSpeed(speed))));
        if (DEFAULT_FLY_SPEED == speed) {
            lore.add(Component.empty());
            lore.add(MiniText.mm(Strings.text("build.menu.preferences.fly-speed-button.lore.click-edit")));
        } else {
            lore.addAll(MiniText.wrap(Strings.text("build.menu.preferences.fly-speed-button.lore.default", "speed", toFmtSpeed(DEFAULT_FLY_SPEED))));
            lore.add(Component.empty());
            lore.add(MiniText.mm(Strings.text("build.menu.preferences.fly-speed-button.lore.click-reset")));
            lore.add(MiniText.mm(Strings.text("build.menu.preferences.fly-speed-button.lore.click-edit-alt")));
        }

        return MenuStack.of(Material.FEATHER)
                .name(name)
                .lore(lore)
                .build();
    }
}
