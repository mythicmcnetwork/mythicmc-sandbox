package com.mythicmc.sandboxmc.core.gui.signui.input;

import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.text.CoreStrings;
import net.kyori.adventure.sound.Sound;
import net.minestom.server.entity.Player;
import net.minestom.server.sound.SoundEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Consumer;

/**
 * A sign that collects one number. Not a player field: the input has to parse as a double, so it can
 * never carry prose. The blocked wordlists still run, as on every sign.
 */
public class SignUXNumberInput {
    private static final Logger LOG = LoggerFactory.getLogger(SignUXNumberInput.class);
    private static final Sound ERROR = Sound.sound(SoundEvent.ENTITY_VILLAGER_NO, Sound.Source.PLAYER, 1f, 1.1f);

    private double min = 0.0;
    private double max = 100.0;

    public SignUXNumberInput min(double min) {
        this.min = min;
        return this;
    }

    public SignUXNumberInput bounds(double a, double b) {
        min = Math.min(a, b);
        max = Math.max(a, b);
        return this;
    }

    public Consumer<String[]> build(Player player, Consumer<Double> consumer) {
        return lines -> {
            String error = validate(player, lines[0].trim());
            if (error != null) {
                player.sendMessage(MiniText.mm(error));
                player.playSound(ERROR);
            } else {
                try {
                    consumer.accept(Double.parseDouble(lines[0].trim()));
                } catch (RuntimeException e) {
                    player.sendMessage(MiniText.mm(CoreStrings.text(player, "gui.number-error")));
                    LOG.error("Sign number input consumer failed for {}", player.getUsername(), e);
                    return;
                }
            }
            if (player.getOpenInventory() instanceof ChestMenuInv chestInv) {
                chestInv.getMenu().display(player);
            }
        };
    }

    private String validate(Player player, String raw) {
        double num;
        try {
            num = Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            return CoreStrings.text(player, "gui.number-not-number");
        }
        if (!Double.isFinite(num)) {
            return CoreStrings.text(player, "gui.number-invalid");
        }
        if (num < min) {
            return CoreStrings.text(player, "gui.number-too-small", "min", min);
        }
        return num > max ? CoreStrings.text(player, "gui.number-too-big", "max", max) : null;
    }

    public void display(Player player, String signLine, Consumer<Double> consumer) {
        SignUX.display(player, SignUX.inputLines(signLine, min, max), build(player, consumer));
    }
}
