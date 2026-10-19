package com.mythicmc.sandboxmc.build.ux.messaging;

import com.mythicmc.sandboxmc.build.support.CoolSound;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.minestom.server.sound.SoundEvent;


public class CreativeBroadcasterWithInitiator {
    private final BuildPlayer player;
    private final CreativeBroadcaster broadcaster;

    public CreativeBroadcasterWithInitiator(BuildPlayer player, CreativeBroadcaster broadcaster) {
        this.player = player;
        this.broadcaster = broadcaster;
    }

    public SentMessage send(MsgCat category, TextColor subjectColor, String subject, Component details) {
        return broadcaster.send(player.getPlayer(), category, subjectColor, subject, details);
    }

    public SentMessage send(MsgCat category, TextColor subjectColor, String subject, Component details, SoundEvent sound, Pitch pitch) {
        return broadcaster.send(player.getPlayer(), category, subjectColor, subject, details, sound, pitch);
    }

    public SentMessage send(MsgCat category, TextColor subjectColor, String subject, Component details, SoundEvent sound, Pitch pitch, double volume) {
        return broadcaster.send(player.getPlayer(), category, subjectColor, subject, details, sound, pitch, volume);
    }

    public SentMessage send(MsgCat category, TextColor subjectColor, String subject, Component details, SoundEvent sound, double pitch) {
        return broadcaster.send(player.getPlayer(), category, subjectColor, subject, details, sound, pitch);
    }

    public SentMessage send(MsgCat category, TextColor subjectColor, String subject, Component details, CoolSound sound) {
        return broadcaster.send(player.getPlayer(), category, subjectColor, subject, details, sound.soundEvent(), sound.pitch());
    }

}
