package com.mythicmc.sandboxmc.build.menu.blueprints;

import com.mythicmc.sandboxmc.moderation.TextFilter;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.worldedit.BlueprintMeta;
import com.mythicmc.sandboxmc.worldedit.BlueprintStore;
import com.mythicmc.sandboxmc.worldedit.WorldEdit;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.CompletableFuture;

public class SaveSelectionButton implements ChestButton {
    private static final Logger LOGGER = LoggerFactory.getLogger(SaveSelectionButton.class);
    private final BlueprintsMenu menu;

    public SaveSelectionButton(BlueprintsMenu menu) {
        this.menu = menu;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = menu.getPlayer();

        if (SandboxServices.blueprints().atMax(player.getUuid())) {
            player.playSound(SoundEvent.ENTITY_ALLAY_HURT, 1.8f);
            player.sendPit(NamedTextColor.RED, Strings.text("build.menu.blueprints.save-selection-button.full-title"),
                    MiniText.mm(Strings.text("build.menu.blueprints.save-selection-button.full", "max", BlueprintStore.MAX_BLUEPRINTS)));
            menu.reload().display(player.getPlayer());
            return;
        }

        WorldEdit.BlueprintCapture capture = WorldEdit.captureSelection(player.getPlayer(), menu.getHouse());
        if (capture == null) {
            // captureSelection already messaged why (no selection, wrong sandbox, or over the cap).
            player.playSound(SoundEvent.ENTITY_ALLAY_HURT, 1.8f);
            menu.reload().display(player.getPlayer());
            return;
        }

        SignUX.display(player.getPlayer(), SignUX.inputLines(Strings.text("build.menu.blueprints.save-selection-button.sign-prompt")), inputs -> {
            String name = inputs[0].trim();
            if (name.isEmpty() || TextFilter.rejectIfBlocked(player.getPlayer(), name)) {
                player.playSound(SoundEvent.ENTITY_ALLAY_HURT, 1.8f);
                menu.reload().display(player.getPlayer());
                return;
            }
            // The selection could have changed while the sign was open.
            WorldEdit.BlueprintCapture fresh = WorldEdit.captureSelection(player.getPlayer(), menu.getHouse());
            if (fresh == null) {
                player.playSound(SoundEvent.ENTITY_ALLAY_HURT, 1.8f);
                menu.reload().display(player.getPlayer());
                return;
            }
            // The capture reads the world on the tick; writing the file is disk I/O and runs off it.
            CompletableFuture.supplyAsync(() -> SandboxServices.blueprints()
                            .save(player.getUuid(), player.getUsername(), name, fresh.clip()), BlueprintStore.IO)
                    .whenCompleteAsync((meta, error) -> {
                        if (error != null) {
                            LOGGER.error("Saving blueprint {} for {} failed", name, player.getUuid(), error);
                        }
                        saved(player, name, error == null ? meta : null);
                    }, player.scheduler());
        });
    }

    private void saved(BuildPlayer player, String name, BlueprintMeta meta) {
        if (meta == null) {
            player.playSound(SoundEvent.ENTITY_ALLAY_HURT, 1.8f);
            player.sendPit(NamedTextColor.RED, Strings.text("build.menu.blueprints.save-selection-button.error-title"),
                    MiniText.mm(Strings.text("build.menu.blueprints.save-selection-button.error")));
            menu.reload().display(player.getPlayer());
            return;
        }
        player.playSound(SoundEvent.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, Pitch.base(1.0).addRand(0.1));
        player.sendPit(NamedTextColor.GREEN, Strings.text("build.menu.blueprints.save-selection-button.saved-title"),
                MiniText.mm(Strings.text("build.menu.blueprints.save-selection-button.saved", "name", MiniText.escape(name), "count", meta.blockCount())));
        menu.reload().display(player.getPlayer());
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.menu.blueprints.save-selection-button.title"));

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.menu.blueprints.save-selection-button.lore.description"));
        lore.addEmpty();
        lore.add(Strings.text("build.menu.blueprints.save-selection-button.lore.used", "count", SandboxServices.blueprints().count(player.getUuid()),
                "max", BlueprintStore.MAX_BLUEPRINTS));
        lore.addEmpty();
        lore.add(Strings.text("build.menu.blueprints.save-selection-button.lore.cta"));

        return MenuStack.of(Material.LIME_DYE, name, lore);
    }
}
