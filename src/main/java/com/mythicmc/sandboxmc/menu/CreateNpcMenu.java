package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.npc.Npc;
import com.mythicmc.sandboxmc.npc.SpawnableEntities;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.perf.EntityLimits;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;

public final class CreateNpcMenu extends ChestMenu {

    private final String query;
    private final MenuList<EntityType> menuList;

    public CreateNpcMenu(int page, String query) {
        super(Strings.text("menu.create-npc-menu.title"));
        this.query = query;
        this.menuList = new MenuList<>(this, ChestLayouts.INSIDE, this::row);
        setTitleFunction(p -> menuList.titleWithPages(MiniText.mm(title(query))));
    }

    public void open(Player player) {
        display(player);
    }

    private static String title(String query) {
        if (query == null || query.isBlank()) {
            return Strings.text("menu.create-npc-menu.title");
        }
        return Strings.text("menu.create-npc-menu.search-title", "query", query);
    }

    @Override
    protected void registerButtons() {
        menuList.distribute(new ArrayList<>(SpawnableEntities.matching(query)), this::reg);
        reg(size.bottomCenter() - 1, new TileButton(backTile(), this::goBack));
        reg(size.bottomCenter(), new TileButton(MenuBar.close(), Player::closeInventory));
        reg(size.bottomCenter() + 1, new SearchButton());
    }

    private ChestButton row(EntityType type) {
        Component name = SpawnableEntities.displayName(type).color(MiniText.TITLE_COLOR);
        Lore lore = new Lore();
        lore.add(MiniText.mm(Strings.text("menu.create-npc-menu.row.id", "id", type.key().value())));
        lore.addEmpty();
        lore.add(Strings.text("menu.create-npc-menu.row.cta"));
        ItemStack item = MenuStack.of(SpawnableEntities.icon(type), name, lore);
        return new TileButton(item, player -> create(player, type));
    }

    private void create(Player player, EntityType type) {
        Instance instance = player.getInstance();
        if (instance == null) {
            Sounds.fail(player);
            return;
        }
        if (EntityLimits.npcsFull(instance)) {
            Sounds.fail(player);
            Msg.fail(player, Strings.text("menu.create-npc-menu.npc-limit", "max", EntityLimits.MAX_NPCS));
            return;
        }
        Npc npc = new Npc(type);
        npc.setInstance(instance, player.getPosition());
        AuditLog.record(player, AuditAction.NPC_CREATED, SpawnableEntities.prettyName(type), null,
                SpawnableEntities.icon(type));
        Sounds.success(player);
        player.closeInventory();
        Msg.banner(player, Msg.SUCCESS, Strings.text("menu.create-npc-menu.spawned.banner"),
                Strings.text("menu.create-npc-menu.spawned.line", "article", SpawnableEntities.article(type),
                        "name", SpawnableEntities.prettyName(type)));
    }

    private final class SearchButton implements ChestButton {
        @Override
        public void clickButton(Player player, ButtonClick click) {
            SignUX.display(player, SignUX.inputLines(Strings.text("menu.create-npc-menu.search.sign-label"),
                    Strings.text("menu.create-npc-menu.search.sign-hint")), inputs -> {
                Sounds.confirm(player);
                new CreateNpcMenu(0, inputs[0]).open(player);
            });
        }

        @Override
        public ItemStack renderButton(Player player) {
            Component name = MiniText.mm(Strings.text("menu.create-npc-menu.search.name"));
            Lore lore = new Lore();
            if (filtering()) {
                lore.add(Strings.text("menu.create-npc-menu.search.filtering", "query", query));
                lore.addEmpty();
                lore.add(Strings.text("menu.create-npc-menu.search.cta-change"));
            } else {
                lore.wrap(Strings.text("menu.create-npc-menu.search.description"));
                lore.addEmpty();
                lore.add(Strings.text("menu.create-npc-menu.search.cta-search"));
            }
            return MenuStack.of(Material.OAK_HANGING_SIGN, name, lore);
        }
    }

    private boolean filtering() {
        return query != null && !query.isBlank();
    }

    private ItemStack backTile() {
        return MenuBar.back(filtering() ? Strings.text("menu.create-npc-menu.title")
                : Strings.text("menu.create-npc-menu.sandbox-manager"));
    }

    private void goBack(Player player) {
        if (filtering()) {
            new CreateNpcMenu(0, null).open(player);
        } else {
            new HouseManageMenu().open(player);
        }
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.NPCS);
    }
}
