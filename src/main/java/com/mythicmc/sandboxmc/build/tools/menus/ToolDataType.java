package com.mythicmc.sandboxmc.build.tools.menus;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.build.ux.messaging.SentMessage;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.minestom.server.color.Color;
import net.minestom.server.sound.SoundEvent;

import java.util.ArrayList;
import java.util.List;

public enum ToolDataType {
    ITEM_BOUND(new Color(210, 140, 140),
            Strings.text("build.tools.menus.tool-data-type.item-bound.subject"),
            Strings.text("build.tools.menus.tool-data-type.item-bound.subtitle")),
    PLAYER_BOUND(new Color(140, 210, 140),
            Strings.text("build.tools.menus.tool-data-type.player-bound.subject"),
            Strings.text("build.tools.menus.tool-data-type.player-bound.subtitle")),
    MASK_BOUND(new Color(207, 135, 255),
            Strings.text("build.tools.menus.tool-data-type.mask-bound.subject"),
            Strings.text("build.tools.menus.tool-data-type.mask-bound.subtitle")),
    PATTERN_BOUND(new Color(255, 135, 213),
            Strings.text("build.tools.menus.tool-data-type.pattern-bound.subject"),
            Strings.text("build.tools.menus.tool-data-type.pattern-bound.subtitle")),
    ;

    private final Color color;
    private final TextColor textColor;
    private final String subject;
    private final String subtitle;

    ToolDataType(Color color, String subject, String subtitle) {
        this.color = color;
        this.textColor = TextColor.color(color.red(), color.green(), color.blue());
        this.subject = subject;
        this.subtitle = subtitle;
    }

    public Color getColor() {
        return color;
    }

    public TextColor getTextColor() {
        return textColor;
    }

    public Component getLoreSubtitle() {
        return MiniText.mm("<dark_gray>" + subtitle);
    }

    public List<Component> lore() {
        List<Component> lore = new ArrayList<>();
        lore.add(getLoreSubtitle());
        lore.add(Component.empty());
        return lore;
    }

    public void sendPit(BuildPlayer player, Component details) {
        player.sendPit(textColor, subject, details);
    }

    public SentMessage sendMsg(BuildPlayer player, Component details) {
        return player.msg().send(MsgCat.TOOL, textColor, subject, details);
    }

    public SentMessage sendMsg(BuildPlayer player, Component details, SoundEvent sound, Pitch pitch) {
        return player.msg().send(MsgCat.TOOL, textColor, subject, details, sound, pitch);
    }

    public SentMessage sendMsg(BuildPlayer player, Component details, SoundEvent sound, double pitch) {
        return player.msg().send(MsgCat.TOOL, textColor, subject, details, sound, pitch);
    }

    public SentMessage sendMsg(BuildPlayer player, Component details, SoundEvent sound, double pitch, double volume) {
        return player.msg().send(MsgCat.TOOL, textColor, subject, details, sound, pitch, volume);
    }
}
