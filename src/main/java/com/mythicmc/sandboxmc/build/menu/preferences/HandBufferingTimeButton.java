package com.mythicmc.sandboxmc.build.menu.preferences;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.legacy.NumberInput;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.legacy.NumberInputButton;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.hand.PlayerChangesByHand;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.sound.SoundEvent;

import java.util.ArrayList;
import java.util.List;


public class HandBufferingTimeButton extends NumberInputButton {
    public static final String ICON = "✋";

    private static final List<Component> LORE = new ArrayList<>();
    static {
        LORE.addAll(MiniText.wrap(Strings.text("build.menu.preferences.hand-buffering-time-button.lore.line1")));
        LORE.add(Component.empty());
        LORE.addAll(MiniText.wrap(Strings.text("build.menu.preferences.hand-buffering-time-button.lore.line2")));
    }

    public static final NumberInput INPUT = new NumberInput(
            CreativeToolType.HAND.getMaterial(), NamedTextColor.DARK_GREEN, ICON,
            Strings.text("build.menu.preferences.hand-buffering-time-button.name"), LORE, null, ToolDataType.PLAYER_BOUND,
            PlayerChangesByHand.DEFAULT_DURATION_SECONDS, 0.2, 10.0,
            p -> p.getCreativeStorage().getHandBufferingTicks() * 0.05,
            (p, valueSeconds) -> p.getCreativeStorage().setHandBufferingTicks((int) Math.round(valueSeconds * 20))
    );

    public HandBufferingTimeButton(int slot) {
        super(slot, INPUT);
    }

    @Override
    public Component getYourLine(BuildPlayer player, double playerValue) {
        return MiniText.mm(Strings.text("build.menu.preferences.hand-buffering-time-button.your-line", "value", formatValue(playerValue)));
    }

    @Override
    public void onSetValue(BuildPlayer player, String colorHex, double before, double after) {
        player.getChangesByHand().setBufferingTicks(player.getCreativeStorage().getHandBufferingTicks());

        player.msg().send(MsgCat.PREFERENCE,
                NamedTextColor.DARK_GREEN, Strings.text("build.menu.preferences.hand-buffering-time-button.pit.title"),
                MiniText.mm(Strings.text("build.menu.preferences.hand-buffering-time-button.pit.message",
                        "before", formatValue(before), "color", colorHex, "after", formatValue(after), "icon", number.iconText())),
                SoundEvent.BLOCK_NOTE_BLOCK_BELL, 1.1, 0.7);
    }

    @Override
    public String formatValue(double value) {
        return getNumberFormat().format(value) + "s";
    }
}
