package com.mythicmc.sandboxmc.sound;

import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.ux.messaging.CreativeMessager;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.function.Consumer;

/**
 * Shared presentation helpers for the Sound Studio menus: back/close buttons plus Kloon feedback sounds and toasts.
 * Navigation clicks already sound via the chest-menu framework.
 */
final class SoundUi {

    static final SoundEvent CONFIRM = SoundEvent.UI_CARTOGRAPHY_TABLE_TAKE_RESULT;

    private SoundUi() {
    }

    static ChestButton back(String label, Consumer<Player> onBack) {
        String key = switch (label) {
            case "Note" -> "note";
            case "Sound Studio" -> "sound-studio";
            default -> "back";
        };
        return new ChestButton() {
            @Override public ItemStack renderButton(Player player) {
                return MenuStack.of(Material.ARROW, MiniText.mm("<title>🔙 <gray>" + Strings.text(player, "sound.sound-ui.back." + key)), new Lore());
            }
            @Override public void clickButton(Player player, ButtonClick click) { onBack.accept(player); }
        };
    }

    static ChestButton close() {
        return new ChestButton() {
            @Override public ItemStack renderButton(Player player) {
                return MenuStack.of(Material.BARRIER, MiniText.mm("<red>" + Strings.text(player, "sound.sound-ui.close")), new Lore());
            }
            @Override public void clickButton(Player player, ButtonClick click) { player.closeInventory(); }
        };
    }

    static void confirm(Player player) {
        player.playSound(Sound.sound(CONFIRM, Sound.Source.PLAYER, 1.0f, Pitch.base(1.0).addRand(0.1).compute()));
    }

    static void fail(Player player) {
        player.playSound(Sound.sound(SoundEvent.ENTITY_ALLAY_HURT, Sound.Source.PLAYER, 1.0f, 1.8f));
    }

    static void pit(Player player, TextColor color, String subject, String message) {
        player.sendMessage(CreativeMessager.createPitPrefixed(null, color, subject, MiniText.mm(message)));
    }

    static void pitError(Player player, String message) {
        pit(player, NamedTextColor.RED, Strings.text(player, "sound.sound-ui.error-title"), message);
    }
}
