package com.mythicmc.sandboxmc.build.menu.blueprints;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.blockvolume.BlockVolumeBuilder;
import com.mythicmc.sandboxmc.build.history.ChangeMeta;
import com.mythicmc.sandboxmc.build.history.builtin.ApplyVolumeChange;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.worldedit.BlueprintMeta;
import com.mythicmc.sandboxmc.worldedit.BlueprintStore;
import com.mythicmc.sandboxmc.worldedit.Clipboard;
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

public class PasteBlueprintButton implements ChestButton {
    private static final Logger LOGGER = LoggerFactory.getLogger(PasteBlueprintButton.class);
    private final BlueprintItemMenu item;

    public PasteBlueprintButton(BlueprintItemMenu item) {
        this.item = item;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = item.getParent().getPlayer();
        BlueprintMeta meta = item.getMeta();
        House house = item.getParent().getHouse();

        // Reading the blueprint file is disk I/O: off the tick, then back on the player's thread to paste.
        CompletableFuture.supplyAsync(() -> SandboxServices.blueprints().load(player.getUuid(), meta.id()), BlueprintStore.IO)
                .whenCompleteAsync((clip, error) -> {
                    if (error != null) {
                        LOGGER.error("Loading blueprint {} of {} failed", meta.id(), player.getUuid(), error);
                    }
                    paste(player, meta, house, error == null ? clip : null);
                }, player.scheduler());
    }

    private void paste(BuildPlayer player, BlueprintMeta meta, House house, Clipboard clip) {
        if (clip == null) {
            player.playSound(SoundEvent.ENTITY_ALLAY_HURT, 1.8f);
            player.sendPit(NamedTextColor.RED, Strings.text("build.menu.blueprints.paste-blueprint-button.error-title"),
                    MiniText.mm(Strings.text("build.menu.blueprints.paste-blueprint-button.error")));
            item.reopen(player);
            return;
        }
        if (player.getPlayer().getInstance() != house.instance()) {
            player.playSound(SoundEvent.ENTITY_ALLAY_HURT, 1.8f);
            player.sendPit(NamedTextColor.RED, Strings.text("build.menu.blueprints.paste-blueprint-button.error-title"),
                    MiniText.mm(Strings.text("build.menu.blueprints.paste-blueprint-button.left")));
            return;
        }
        WorldEdit.Pasted pasted = WorldEdit.pasteBlueprint(player.getPlayer(), house, clip, meta.volume());
        if (pasted == null) {
            // pasteBlueprint already messaged that it would exceed the per-edit cap.
            player.playSound(SoundEvent.ENTITY_ALLAY_HURT, 1.8f);
            item.reopen(player);
            return;
        }
        if (pasted.count() > 0) {
            BlockVolumeBuilder before = new BlockVolumeBuilder();
            BlockVolumeBuilder after = new BlockVolumeBuilder();
            pasted.before().forEach((at, block) -> before.set(at, block));
            pasted.after().forEach((at, block) -> after.set(at, block));
            ChangeMeta change = new ChangeMeta(CreativeToolType.COPY_PASTE,
                    Strings.text("build.menu.blueprints.paste-blueprint-button.change-title"),
                    MiniText.mm(Strings.text("build.menu.blueprints.paste-blueprint-button.change-description", "name", MiniText.escape(meta.name()))),
                    SoundEvent.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, 1.0);
            player.addToHistory(change, new ApplyVolumeChange(before.build(), after.build()));
        }
        player.playSound(SoundEvent.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, Pitch.base(1.0).addRand(0.1));
        player.sendPit(NamedTextColor.GREEN, Strings.text("build.menu.blueprints.paste-blueprint-button.pasted-title"),
                MiniText.mm(Strings.text("build.menu.blueprints.paste-blueprint-button.pasted", "name", MiniText.escape(meta.name()), "count", pasted.count())));
        item.reopen(player);
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.menu.blueprints.paste-blueprint-button.title"));

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.menu.blueprints.paste-blueprint-button.lore.description"));
        lore.addEmpty();
        lore.add(Strings.text("build.menu.blueprints.paste-blueprint-button.lore.cta"));

        return MenuStack.of(Material.PISTON, name, lore);
    }
}
