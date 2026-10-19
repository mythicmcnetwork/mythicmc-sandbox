package com.mythicmc.sandboxmc.build.menu;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.region.RegionsMenu;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

public class CreativeRegionsButton implements ChestButton {
    private final House house;

    public CreativeRegionsButton(House house) {
        this.house = house;
    }

    @Override
    public void clickButton(Player player, ButtonClick click) {
        new RegionsMenu(SandboxServices.engine(), house,
                p -> new CreativeMainMenu(BuildPlayer.of(p)).display(p)).display(player);
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.menu.creative-regions-button.title"));

        Lore lore = new Lore();
        lore.add(MiniText.mm("<cmd>regions"));
        lore.addEmpty();
        lore.wrap(Strings.text("build.menu.creative-regions-button.lore.description"));
        lore.addEmpty();
        lore.add(Strings.text("build.menu.creative-regions-button.lore.cta"));

        return MenuStack.of(Material.BEACON, name, lore);
    }
}
