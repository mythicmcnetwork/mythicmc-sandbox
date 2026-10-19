package com.mythicmc.sandboxmc.build.menu.patterns.use;

import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.menu.util.CreativeConsumer;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.storage.playerdata.gradients.GradientLibrary;
import com.mythicmc.sandboxmc.build.storage.playerdata.gradients.SavedGradient;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.List;

public class SavedGradientsMenu extends ChestMenu {
    private final ChestMenu parent;
    private final BuildPlayer player;
    private final CreativeConsumer<CreativePattern> onSelect;

    private final MenuList<SavedGradient> menuList;

    public SavedGradientsMenu(ChestMenu parent, BuildPlayer player, CreativeConsumer<CreativePattern> onSelect) {
        super(Strings.text("build.menu.patterns.use.saved-gradients-menu.title"));
        this.parent = parent;
        this.player = player;
        this.onSelect = onSelect;

        this.menuList = new MenuList<>(this, ChestLayouts.INSIDE,
                gradient -> new SavedGradientButton(this, gradient, onSelect));
        menuList.withSearch(SavedGradient::name);

        setBreadcrumbs(parent, Strings.text("build.menu.patterns.use.saved-gradients-menu.title"),
                Strings.text("build.menu.patterns.use.saved-gradients-menu.breadcrumb-subtitle"));
    }

    public BuildPlayer getBuildPlayer() {
        return player;
    }

    public ChestMenu getParentMenu() {
        return parent;
    }

    public CreativeConsumer<CreativePattern> getOnSelect() {
        return onSelect;
    }

    @Override
    protected void registerButtons() {
        List<SavedGradient> gradients = GradientLibrary.list(player.getUuid());

        if (gradients.isEmpty()) {
            reg(size.middleCenter(), new NoSavedGradientsButton());
        } else {
            menuList.distribute(gradients, this::reg);
        }

        reg().goBack(parent);
        reg().breadcrumbs();
    }

    @Override
    public ItemStack renderButton(Player viewer) {
        Component name = MiniText.mm(Strings.text("build.menu.patterns.use.saved-gradients-menu.button.title"));

        Lore lore = new Lore();
        lore.add(MiniText.mm(Strings.text("build.menu.patterns.use.saved-gradients-menu.button.lore.subtitle")));
        lore.addEmpty();
        lore.wrap(Strings.text("build.menu.patterns.use.saved-gradients-menu.button.lore.body"));
        lore.addEmpty();
        lore.add(MiniText.mm(Strings.text("build.menu.patterns.use.saved-gradients-menu.button.lore.kept",
                "count", GradientLibrary.count(viewer.getUuid()), "limit", GradientLibrary.LIMIT)));
        lore.addEmpty();
        lore.add(Strings.text("build.menu.patterns.use.saved-gradients-menu.button.lore.click"));

        return MenuStack.of(Material.PAINTING, name, lore);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
