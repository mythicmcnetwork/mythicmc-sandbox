package com.mythicmc.sandboxmc.core.gui.signui.input;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.text.CoreStrings;

import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.sound.SoundEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Consumer;


/**
 * A sign that collects one number. There is deliberately no {@code isPlayerField} here: the input
 * has to parse as a double to get past {@link #build}, so it can never carry prose, and scoring
 * coordinates and page numbers is exactly the noise
 * {@link com.mythicmc.sandboxmc.core.input.PlayerInput} describes. The blocked wordlists still run,
 * as they do on every sign.
 */
public class SignUXNumberInput {
    private static final Logger LOG = LoggerFactory.getLogger(SignUXNumberInput.class);

    private double min = 0.0;
    private double max = 100.0;
    private boolean reOpenMenu = true;
    private Consumer<Player> onError = p -> {};

    public SignUXNumberInput min(double min) {
        this.min = min;
        return this;
    }

    public SignUXNumberInput max(double max) {
        this.max = max;
        return this;
    }

    public SignUXNumberInput bounds(double min, double max) {
        if (min <= max) {
            this.min = min;
            this.max = max;
        } else {
            this.min = max;
            this.max = min;
        }
        return this;
    }

    public SignUXNumberInput onError(Consumer<Player> consumer) {
        this.onError = consumer;
        return this;
    }

    public SignUXNumberInput reOpenMenu(boolean reOpen) {
        this.reOpenMenu = reOpen;
        return this;
    }

    public Consumer<String[]> build(Player player, Consumer<Double> consumer) {
        return lines -> {
            double num;
            try {
                num = Double.parseDouble(lines[0].trim());
            } catch (Throwable t) {
                error(player, MiniText.mm(CoreStrings.text(player, "gui.number-not-number")));
                return;
            }

            if (Double.isNaN(num) || !Double.isFinite(num)) {
                error(player, MiniText.mm(CoreStrings.text(player, "gui.number-invalid")));
                return;
            }

            if (num < min) {
                error(player, MiniText.mm(CoreStrings.text(player, "gui.number-too-small", "min", min)));
                return;
            }
            if (num > max) {
                error(player, MiniText.mm(CoreStrings.text(player, "gui.number-too-big", "max", max)));
                return;
            }

            try {
                consumer.accept(num);
                maybeReOpenMenu(player);
            } catch (Throwable t) {
                player.sendMessage(MiniText.mm(CoreStrings.text(player, "gui.number-error")));
                LOG.error("Error in sign menu number input consumer", t);
            }
        };
    }

    public void display(Player player, String signLine, Consumer<Double> consumer) {
        String[] displayLines = SignUX.inputLines(signLine, min, max);
        SignUX.display(player, displayLines, build(player, consumer));
    }

    private void error(Player player, Component msg) {
        player.sendMessage(msg);
        player.playSound(Sound.sound(SoundEvent.ENTITY_VILLAGER_NO, Sound.Source.PLAYER, 1f, 1.1f));

        try {
            onError.accept(player);
            maybeReOpenMenu(player);
        } catch (Throwable t) {
            LOG.error("Error in error handler in sign menu number input", t);
        }
    }

    private void maybeReOpenMenu(Player player) {
        if (reOpenMenu) {
            if (player.getOpenInventory() instanceof ChestMenuInv chestInv) {
                chestInv.getMenu().display(player);
            }
        }
    }
}
