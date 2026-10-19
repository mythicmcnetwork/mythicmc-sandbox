package com.mythicmc.sandboxmc.sound;

import com.mythicmc.sandboxmc.build.support.Pitch;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.minestom.server.entity.Player;
import net.minestom.server.sound.SoundEvent;

/** Shared UI sounds, centralised so the whole server sounds the same. */
public final class Sounds {

    private static final Sound SUCCESS = of("minecraft:entity.experience_orb.pickup", 0.7f, 1.4f);
    private static final Sound FAIL = of("minecraft:block.note_block.bass", 0.8f, 0.7f);
    private static final Sound CLICK = of("minecraft:ui.button.click", 0.5f, 1.0f);

    public static void success(Player player) {
        player.playSound(SUCCESS);
    }

    public static void fail(Player player) {
        player.playSound(FAIL);
    }

    public static void click(Player player) {
        player.playSound(CLICK);
    }

    /**
     * The papery "committed" confirmation for a save, rename or apply, jittered so repeats differ. Heavier than {@link
     * #success}.
     */
    public static void confirm(Player player) {
        player.playSound(Sound.sound(SoundEvent.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, Sound.Source.MASTER,
                1f, Pitch.base(1.0).addRand(0.1).compute()));
    }

    private static Sound of(String key, float volume, float pitch) {
        return Sound.sound(Key.key(key), Sound.Source.MASTER, volume, pitch);
    }

    private Sounds() {
    }
}
