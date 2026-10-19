package com.mythicmc.sandboxmc.build.menu.blueprints;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.moderation.TextFilter;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.worldedit.BlueprintMeta;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

public class RenameBlueprintButton implements ChestButton {
    private final BlueprintItemMenu item;

    public RenameBlueprintButton(BlueprintItemMenu item) {
        this.item = item;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = item.getParent().getPlayer();
        BlueprintMeta meta = item.getMeta();

        SignUX.display(player.getPlayer(), SignUX.inputLines(Strings.text("build.menu.blueprints.rename-blueprint-button.sign-prompt")), inputs -> {
            String newName = inputs[0].trim();
            if (newName.isEmpty() || TextFilter.rejectIfBlocked(player.getPlayer(), newName)) {
                player.playSound(SoundEvent.ENTITY_ALLAY_HURT, 1.8f);
                item.reopen(player);
                return;
            }
            SandboxServices.blueprints().rename(player.getUuid(), meta.id(), newName);
            player.playSound(SoundEvent.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, Pitch.base(1.0).addRand(0.1));
            player.sendPit(NamedTextColor.LIGHT_PURPLE, Strings.text("build.menu.blueprints.rename-blueprint-button.renamed-title"),
                    MiniText.mm(Strings.text("build.menu.blueprints.rename-blueprint-button.renamed", "name", MiniText.escape(newName))));
            item.reopen(player);
        });
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.menu.blueprints.rename-blueprint-button.title"));

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.menu.blueprints.rename-blueprint-button.lore.description"));
        lore.addEmpty();
        lore.add(Strings.text("build.menu.blueprints.rename-blueprint-button.lore.cta"));

        return MenuStack.of(Material.WRITABLE_BOOK, name, lore);
    }
}
