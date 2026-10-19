package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.npc.Npc;
import com.mythicmc.sandboxmc.npc.SpawnableEntities;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;

public final class ChangeNpcTypeMenu extends ChestMenu {

    private final Npc npc;
    private final String query;
    private final MenuList<EntityType> menuList;

    public ChangeNpcTypeMenu(Npc npc, int page, String query) {
        super(Strings.text("menu.change-npc-type-menu.title"));
        this.npc = npc;
        this.query = query;
        this.menuList = new MenuList<>(this, ChestLayouts.INSIDE, this::row);
        setTitleFunction(p -> menuList.titleWithPages(MiniText.mm(title(query))));
    }

    public void open(Player player) {
        display(player);
    }

    private static String title(String query) {
        if (query == null || query.isBlank()) {
            return Strings.text("menu.change-npc-type-menu.title");
        }
        return Strings.text("menu.change-npc-type-menu.search-title", "query", query);
    }

    @Override
    protected void registerButtons() {
        menuList.distribute(new ArrayList<>(SpawnableEntities.matching(query)), this::reg);
        reg(size.bottomCenter() - 1, new TileButton(backTile(), player -> new NpcEditMenu(npc).open(player)));
        reg(size.bottomCenter(), new TileButton(MenuBar.close(), Player::closeInventory));
        reg(size.bottomCenter() + 1, new SearchButton());
    }

    private ChestButton row(EntityType type) {
        boolean isCurrent = type.equals(npc.getEntityType());
        Component name = SpawnableEntities.displayName(type).color(MiniText.TITLE_COLOR);
        Lore lore = new Lore();
        lore.add(MiniText.mm(Strings.text("menu.change-npc-type-menu.row.id", "id", type.key().value())));
        lore.addEmpty();
        lore.add(isCurrent ? Strings.text("menu.change-npc-type-menu.row.current")
                : Strings.text("menu.change-npc-type-menu.row.cta"));
        ItemStack item = MenuStack.of(SpawnableEntities.icon(type), name, lore);
        return new TileButton(item, player -> select(player, type));
    }

    private void select(Player player, EntityType type) {
        if (type.equals(npc.getEntityType())) {
            Sounds.fail(player);
            return;
        }
        // Retype despawns this NPC and returns the replacement; carry on with that one.
        Npc replacement = npc.retype(type);
        Sounds.success(player);
        Msg.changed(player, Msg.SUCCESS, "menu.change-npc-type-menu.feedback.subject",
                "menu.change-npc-type-menu.feedback.changed", "type", SpawnableEntities.prettyName(type));
        new NpcEditMenu(replacement).open(player);
    }

    private final class SearchButton implements ChestButton {
        @Override
        public void clickButton(Player player, ButtonClick click) {
            SignUX.display(player, SignUX.inputLines(Strings.text("menu.change-npc-type-menu.search.sign-label"),
                    Strings.text("menu.change-npc-type-menu.search.sign-hint")), inputs -> {
                Sounds.confirm(player);
                new ChangeNpcTypeMenu(npc, 0, inputs[0]).open(player);
            });
        }

        @Override
        public ItemStack renderButton(Player player) {
            boolean filtering = query != null && !query.isBlank();
            Component name = MiniText.mm(Strings.text("menu.change-npc-type-menu.search.name"));
            Lore lore = new Lore();
            if (filtering) {
                lore.add(Strings.text("menu.change-npc-type-menu.search.filtering", "query", query));
                lore.addEmpty();
                lore.add(Strings.text("menu.change-npc-type-menu.row.cta"));
            } else {
                lore.wrap(Strings.text("menu.change-npc-type-menu.search.description"));
                lore.addEmpty();
                lore.add(Strings.text("menu.change-npc-type-menu.search.cta-search"));
            }
            return MenuStack.of(Material.OAK_HANGING_SIGN, name, lore);
        }
    }

    private ItemStack backTile() {
        Lore lore = new Lore();
        lore.add(Strings.text("menu.change-npc-type-menu.back-tile.lore"));
        return MenuStack.of(Material.ARROW, MiniText.mm(Strings.text("menu.change-npc-type-menu.back-tile.name")), lore);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.NPCS);
    }
}
