package com.mythicmc.sandboxmc.gui;

import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.menu.TileButton;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

final class GuiIdPickerMenu extends ChestMenu {

    private final List<String> ids;
    private final BiConsumer<Player, String> onPick;
    private final Consumer<Player> back;
    private final String backTitle;
    private final MenuList<String> menuList;

    GuiIdPickerMenu(List<String> ids, BiConsumer<Player, String> onPick, Consumer<Player> back, String backTitle) {
        super(Strings.text("gui.gui-id-picker-menu.title"));
        this.ids = ids;
        this.onPick = onPick;
        this.back = back;
        this.backTitle = backTitle;
        this.menuList = new MenuList<String>(this, ChestLayouts.INSIDE, this::row).withSearch(id -> id);
        setTitleFunction(p -> menuList.titleWithPages(MiniText.mm(Strings.text("gui.gui-id-picker-menu.title"))));
    }

    @Override
    protected void registerButtons() {
        menuList.distribute(ids.stream().sorted().toList(), this::reg);
        Component name = MiniText.mm("<title>🔙 <gray>" + MiniText.escape(backTitle));
        reg(size.bottomCenter(), new TileButton(MenuStack.of(Material.ARROW, name, new Lore()), back));
    }

    private ChestButton row(String id) {
        Lore lore = new Lore();
        lore.add(Strings.text("gui.gui-id-picker-menu.row.cta"));
        ItemStack item = MenuStack.of(Material.CHEST, MiniText.mm("<title>" + MiniText.escape(id)), lore);
        return new TileButton(item, p -> onPick.accept(p, id));
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
