package com.mythicmc.sandboxmc.core.gui.builtin.async;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.text.CoreStrings;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.ChestButtonCooldown;
import net.minestom.server.entity.Player;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;


public abstract class AsyncFetchOnClickButton<TData> implements ChestButton {
    private static final Logger LOG = LoggerFactory.getLogger(AsyncFetchOnClickButton.class);

    private final ChestButtonCooldown cooldown = new ChestButtonCooldown(Duration.ofMillis(750));

    @Override
    public final void clickButton(Player player, ButtonClick click) {
        if (!cooldown.cooldownIfPossible(player.getUuid())) {
            return;
        }

        fetchAndHandleClick(player);
    }

    public final void fetchAndHandleClick(Player player) {
        CompletableFuture<TData> fetchData = fetchData(player);
        fetchData.whenCompleteAsync((data, t) -> {
            try {
                if (t != null) {
                    onDataFetchError(player, t);
                    return;
                }

                handleClickWithData(player, data);
            } catch (Throwable t2) {
                LOG.error("Error handling async button click", t2);
            }
        }, player.scheduler());
    }

    public abstract CompletableFuture<TData> fetchData(Player player);

    public void onDataFetchError(Player player, Throwable t) {
        player.sendMessage(MiniText.mm(CoreStrings.text(player, "gui.button-fetch-error")));
        player.closeInventory();

        LOG.error(("Error in " + String.valueOf(getClass().getName()) + " async button data fetching"), t);
    }

    public abstract void handleClickWithData(Player player, TData data);
}
