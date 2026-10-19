package com.mythicmc.sandboxmc.build.menu.blueprints;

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

public class ImportBlueprintButton implements ChestButton {
    private static final Logger LOGGER = LoggerFactory.getLogger(ImportBlueprintButton.class);
    private final BlueprintsMenu menu;

    public ImportBlueprintButton(BlueprintsMenu menu) {
        this.menu = menu;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = menu.getPlayer();

        SignUX.display(player.getPlayer(), SignUX.inputLines(Strings.text("build.menu.blueprints.import-blueprint-button.sign-prompt")), inputs -> {
            String code = inputs[0].trim();
            if (code.isEmpty()) {
                player.playSound(SoundEvent.ENTITY_ALLAY_HURT, 1.8f);
                menu.reload().display(player.getPlayer());
                return;
            }
            if (SandboxServices.blueprints().importRateLimited(player.getUuid(), System.currentTimeMillis())) {
                player.playSound(SoundEvent.ENTITY_ALLAY_HURT, 1.8f);
                player.sendPit(NamedTextColor.RED, Strings.text("build.menu.blueprints.import-blueprint-button.slow-down-title"),
                        MiniText.mm(Strings.text("build.menu.blueprints.import-blueprint-button.slow-down",
                                "max", BlueprintStore.IMPORTS_PER_MINUTE)));
                menu.reload().display(player.getPlayer());
                return;
            }
            if (SandboxServices.blueprints().atImportMax(player.getUuid())) {
                player.playSound(SoundEvent.ENTITY_ALLAY_HURT, 1.8f);
                player.sendPit(NamedTextColor.RED, Strings.text("build.menu.blueprints.import-blueprint-button.full-title"),
                        MiniText.mm(Strings.text("build.menu.blueprints.import-blueprint-button.imports-full",
                                "max", BlueprintStore.MAX_IMPORTS)));
                menu.reload().display(player.getPlayer());
                return;
            }
            if (SandboxServices.blueprints().atMax(player.getUuid())) {
                player.playSound(SoundEvent.ENTITY_ALLAY_HURT, 1.8f);
                player.sendPit(NamedTextColor.RED, Strings.text("build.menu.blueprints.import-blueprint-button.full-title"),
                        MiniText.mm(Strings.text("build.menu.blueprints.import-blueprint-button.full", "max", BlueprintStore.MAX_BLUEPRINTS)));
                menu.reload().display(player.getPlayer());
                return;
            }
            // An import copies the blueprint file: disk I/O, so off the tick and back to the player's thread.
            CompletableFuture.supplyAsync(() -> SandboxServices.blueprints().importByCode(player.getUuid(), code), BlueprintStore.IO)
                    .whenCompleteAsync((imported, error) -> {
                        if (error != null) {
                            LOGGER.error("Importing blueprint code {} for {} failed", code, player.getUuid(), error);
                        }
                        imported(player, code, error == null ? imported : null);
                    }, player.scheduler());
        });
    }

    private void imported(BuildPlayer player, String code, BlueprintMeta imported) {
        if (imported == null) {
            player.playSound(SoundEvent.ENTITY_ALLAY_HURT, 1.8f);
            player.sendPit(NamedTextColor.RED, Strings.text("build.menu.blueprints.import-blueprint-button.not-found-title"),
                    MiniText.mm(Strings.text("build.menu.blueprints.import-blueprint-button.not-found", "code", MiniText.escape(code))));
            menu.reload().display(player.getPlayer());
            return;
        }
        player.playSound(SoundEvent.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, Pitch.base(1.0).addRand(0.1));
        player.sendPit(NamedTextColor.GREEN, Strings.text("build.menu.blueprints.import-blueprint-button.imported-title"),
                MiniText.mm(Strings.text("build.menu.blueprints.import-blueprint-button.imported", "name", MiniText.escape(imported.name()),
                        "author", BlueprintItemMenu.authorLabel(imported, player.getUuid()))));
        menu.reload().display(player.getPlayer());
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.menu.blueprints.import-blueprint-button.title"));

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.menu.blueprints.import-blueprint-button.lore.description"));
        lore.addEmpty();
        lore.add(Strings.text("build.menu.blueprints.import-blueprint-button.lore.cta"));

        return MenuStack.of(Material.NAME_TAG, name, lore);
    }
}
