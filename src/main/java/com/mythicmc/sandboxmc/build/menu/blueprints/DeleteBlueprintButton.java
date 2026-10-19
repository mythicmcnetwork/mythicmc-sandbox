package com.mythicmc.sandboxmc.build.menu.blueprints;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.worldedit.BlueprintMeta;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

public class DeleteBlueprintButton implements ChestButton {
    private final BlueprintItemMenu item;

    public DeleteBlueprintButton(BlueprintItemMenu item) {
        this.item = item;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = item.getParent().getPlayer();
        BlueprintMeta meta = item.getMeta();

        SandboxServices.blueprints().delete(player.getUuid(), meta.id());
        player.playSound(SoundEvent.ENTITY_DRAGON_FIREBALL_EXPLODE, 1.9f, 0.35f);
        player.sendPit(NamedTextColor.RED, Strings.text("build.menu.blueprints.delete-blueprint-button.deleted-title"),
                MiniText.mm(Strings.text("build.menu.blueprints.delete-blueprint-button.deleted", "name", MiniText.escape(meta.name()))));

        item.getParent().reload().display(player.getPlayer());
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.menu.blueprints.delete-blueprint-button.title"));

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.menu.blueprints.delete-blueprint-button.lore.description"));
        lore.addEmpty();
        lore.add(Strings.text("build.menu.blueprints.delete-blueprint-button.lore.cta"));

        return MenuStack.of(Material.TNT, name, lore);
    }
}
