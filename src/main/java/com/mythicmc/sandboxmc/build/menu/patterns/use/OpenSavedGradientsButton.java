package com.mythicmc.sandboxmc.build.menu.patterns.use;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.menu.util.CreativeConsumer;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.storage.playerdata.gradients.GradientLibrary;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

/** Opens on click: the library is per player, and a tile is built before anyone clicks. */
public class OpenSavedGradientsButton implements ChestButton {
    private final ChestMenu parent;
    private final CreativeConsumer<CreativePattern> onSelect;

    public OpenSavedGradientsButton(ChestMenu parent, CreativeConsumer<CreativePattern> onSelect) {
        this.parent = parent;
        this.onSelect = onSelect;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);
        new SavedGradientsMenu(parent, player, onSelect).display(p);
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.menu.patterns.use.open-saved-gradients-button.title"));

        Lore lore = new Lore();
        lore.add(MiniText.mm(Strings.text("build.menu.patterns.use.open-saved-gradients-button.lore.subtitle")));
        lore.addEmpty();
        lore.wrap(Strings.text("build.menu.patterns.use.open-saved-gradients-button.lore.body"));
        lore.addEmpty();
        lore.add(MiniText.mm(Strings.text("build.menu.patterns.use.open-saved-gradients-button.lore.kept",
                "count", GradientLibrary.count(player.getUuid()), "limit", GradientLibrary.LIMIT)));
        lore.addEmpty();
        lore.add(Strings.text("build.menu.patterns.use.open-saved-gradients-button.lore.click"));

        return MenuStack.of(Material.PAINTING, name, lore);
    }
}
