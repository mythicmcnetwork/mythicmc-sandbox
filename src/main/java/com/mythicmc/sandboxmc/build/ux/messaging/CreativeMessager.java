package com.mythicmc.sandboxmc.build.ux.messaging;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.Nullable;


public class CreativeMessager {
    private final BuildPlayer player;

    public CreativeMessager(BuildPlayer player) {
        this.player = player;
    }

    public SentMessage send(MsgCat category, TextColor subjectColor, String subject, Component details) {
        return send(category, subjectColor, subject, details, null, 1.0, 1.0);
    }

    public SentMessage send(MsgCat category, TextColor subjectColor, String subject, Component details, SoundEvent sound, double pitch) {
        return send(category, subjectColor, subject, details, sound, pitch, 1.0);
    }

    public SentMessage send(MsgCat category, TextColor subjectColor, String subject, Component details, SoundEvent sound, Pitch pitch) {
        return send(category, subjectColor, subject, details, sound, pitch, 1.0);
    }

    public SentMessage send(MsgCat category, TextColor subjectColor, String subject, Component details, SoundEvent sound, double pitch, double volume) {
        return send(category, subjectColor, subject, details, sound, Pitch.base(pitch), volume);
    }

    public SentMessage send(MsgCat category, TextColor subjectColor, String subject, Component details, SoundEvent sound, Pitch pitch, double volume) {
        int buildersOnline = countOnlinePlayersWhoCanBuild(player.getCreativeInstance());

        String initiatorName = player.getDisplayMM();
        String chatHex = NamedTextColor.DARK_GRAY.asHexString();

        Component prefix = buildersOnline > 1 ? MiniText.mm(String.valueOf(initiatorName) + "<" + String.valueOf(chatHex) + ">>") : null;
        Component pitMsg = createPitPrefixed(prefix, subjectColor, subject, details);

        MessagingState state = player.getCreativeStorage().getMessaging().getSelf();

        if (sound != null) {
            player.playSound(sound, pitch, volume);
        }

        if (state == MessagingState.CHAT || category.isAlwaysSentToChat()) {
            player.sendMessage(pitMsg);
        } else if (state == MessagingState.ACTION_BAR) {
            player.getActionBar().queue(pitMsg);
        }

        return new SentMessage(subjectColor, subject, details, sound, pitch, volume);
    }

    public static int countOnlinePlayersWhoCanBuild(CreativeInstance instance) {
        return (int) instance.streamPlayers()
                .filter(BuildPlayer::canEditWorld)
                .count();
    }

    public static Component createPitPrefixed(@Nullable Component prefix, TextColor color, String subject, Component details) {
        String hexColor = color.asHexString();

        Component msg = Component.empty();

        String subjectFmt = subject.toUpperCase();
        if (!subjectFmt.endsWith("!")) {
            subjectFmt = subjectFmt + "!";
        }

        msg = msg.append(MiniText.mm("<b><" + String.valueOf(hexColor) + ">" + String.valueOf(subjectFmt) + "</" + String.valueOf(hexColor) + "></b> "));
        if (prefix != null) {
            msg = msg.append(prefix).appendSpace();
        }
        msg = msg.append(details);

        return msg;
    }
}
