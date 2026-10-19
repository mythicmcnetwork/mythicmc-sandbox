package com.mythicmc.sandboxmc.build.commands.tools.api.give;

import com.mythicmc.sandboxmc.build.support.Pitch;
import net.kyori.adventure.text.Component;
import net.minestom.server.sound.SoundEvent;

public record ToolEditFx(
        Component details,
        SoundEvent sound,
        Pitch pitch
) {
    public ToolEditFx(Component details, SoundEvent sound, double pitch) {
        this(details, sound, Pitch.base(pitch));
    }
}
