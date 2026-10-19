package com.mythicmc.sandboxmc.build.menu.blueprints;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.worldedit.BlueprintMeta;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

public class ShareBlueprintButton implements ChestButton {
    private final BlueprintItemMenu item;

    public ShareBlueprintButton(BlueprintItemMenu item) {
        this.item = item;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = item.getParent().getPlayer();
        BlueprintMeta meta = item.getMeta();

        String code = SandboxServices.blueprints().share(player.getUuid(), meta.id());
        if (code == null) {
            player.playSound(SoundEvent.ENTITY_ALLAY_HURT, 1.8f);
            player.sendPit(NamedTextColor.RED, Strings.text("build.menu.blueprints.share-blueprint-button.error-title"),
                    MiniText.mm(Strings.text("build.menu.blueprints.share-blueprint-button.error")));
            item.reopen(player);
            return;
        }
        player.playSound(SoundEvent.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, Pitch.base(1.0).addRand(0.1));
        player.sendPit(NamedTextColor.AQUA, Strings.text("build.menu.blueprints.share-blueprint-button.shared-title"),
                MiniText.mm(Strings.text("build.menu.blueprints.share-blueprint-button.shared", "code", code)));
        item.reopen(player);
    }

    @Override
    public ItemStack renderButton(Player player) {
        BlueprintMeta meta = item.getMeta();
        Component name = MiniText.mm(Strings.text("build.menu.blueprints.share-blueprint-button.title"));

        Lore lore = new Lore();
        if (meta.shareCode() != null) {
            lore.wrap(Strings.text("build.menu.blueprints.share-blueprint-button.lore.shared", "code", meta.shareCode()));
            lore.addEmpty();
            lore.add(Strings.text("build.menu.blueprints.share-blueprint-button.lore.shared-cta"));
        } else {
            lore.wrap(Strings.text("build.menu.blueprints.share-blueprint-button.lore.unshared"));
            lore.addEmpty();
            lore.add(Strings.text("build.menu.blueprints.share-blueprint-button.lore.unshared-cta"));
        }

        return MenuStack.of(Material.NAME_TAG, name, lore);
    }
}
