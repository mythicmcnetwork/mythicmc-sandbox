package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.npc.Npc;
import com.mythicmc.sandboxmc.npc.SpawnableEntities;
import com.mythicmc.sandboxmc.perf.EntityLimits;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

/** The searchable list of spawnable entities: the type of a new NPC, or a new type for an existing one. */
final class NpcTypeMenu extends ChestMenu {

    sealed interface Purpose {
        record Create() implements Purpose {}

        record Change(Npc npc) implements Purpose {}
    }

    private final Purpose purpose;
    private final String query;
    private final String prefix;
    private final MenuList<EntityType> list = new MenuList<>(this, ChestLayouts.INSIDE, this::row);

    NpcTypeMenu(Purpose purpose, String query) {
        super("");
        this.purpose = purpose;
        this.query = query == null ? "" : query;
        this.prefix = purpose instanceof Purpose.Create ? "menu.create-npc-menu." : "menu.change-npc-type-menu.";
        String title = this.query.isBlank() ? Strings.text(prefix + "title")
                : Strings.text(prefix + "search-title", "query", this.query);
        setTitleFunction(p -> list.titleWithPages(MiniText.mm(title)));
    }

    @Override
    protected void registerButtons() {
        list.distribute(SpawnableEntities.matching(query), this::reg);
        reg(size.bottomCenter() - 1, switch (purpose) {
            case Purpose.Create _ -> new TileButton(MenuBar.back(Strings.text(query.isBlank()
                    ? "menu.create-npc-menu.sandbox-manager" : "menu.create-npc-menu.title")), p -> {
                if (query.isBlank()) {
                    new HouseManageMenu().open(p);
                } else {
                    new NpcTypeMenu(purpose, "").display(p);
                }
            });
            case Purpose.Change change -> new TileButton(MenuBar.tile(Material.ARROW,
                    Strings.text("menu.change-npc-type-menu.back-tile.name"),
                    MenuBar.lines(Strings.text("menu.change-npc-type-menu.back-tile.lore"))),
                    p -> new NpcEditMenu(change.npc()).open(p));
        });
        reg(size.bottomCenter(), new TileButton(MenuBar.close(), Player::closeInventory));
        reg(size.bottomCenter() + 1, TileButton.any(searchTile(), p -> SignUX.display(p,
                SignUX.inputLines(Strings.text(prefix + "search.sign-label"), Strings.text(prefix + "search.sign-hint")),
                inputs -> {
                    Sounds.confirm(p);
                    new NpcTypeMenu(purpose, inputs[0]).display(p);
                })));
    }

    private ItemStack searchTile() {
        Lore lore = query.isBlank()
                ? MenuBar.wrapped(Strings.text(prefix + "search.description"), "", Strings.text(prefix + "search.cta-search"))
                : MenuBar.lines(Strings.text(prefix + "search.filtering", "query", query), "",
                        Strings.text(purpose instanceof Purpose.Create ? "menu.create-npc-menu.search.cta-change"
                                : "menu.change-npc-type-menu.row.cta"));
        return MenuBar.tile(Material.OAK_HANGING_SIGN, Strings.text(prefix + "search.name"), lore);
    }

    private TileButton row(EntityType type) {
        boolean current = purpose instanceof Purpose.Change change && type.equals(change.npc().getEntityType());
        Lore lore = MenuBar.lines(Strings.text(prefix + "row.id", "id", type.key().value()), "",
                Strings.text(current ? "menu.change-npc-type-menu.row.current" : prefix + "row.cta"));
        ItemStack item = MenuStack.of(SpawnableEntities.icon(type),
                SpawnableEntities.displayName(type).color(MiniText.TITLE_COLOR), lore);
        return new TileButton(item, player -> {
            switch (purpose) {
                case Purpose.Create _ -> create(player, type);
                case Purpose.Change change -> retype(player, change.npc(), type);
            }
        });
    }

    private static void create(Player player, EntityType type) {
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
        new Npc(type).setInstance(instance, player.getPosition());
        AuditLog.record(player, AuditAction.NPC_CREATED, SpawnableEntities.prettyName(type), null,
                SpawnableEntities.icon(type));
        Sounds.success(player);
        player.closeInventory();
        Msg.banner(player, Msg.SUCCESS, Strings.text("menu.create-npc-menu.spawned.banner"),
                Strings.text("menu.create-npc-menu.spawned.line", "article", SpawnableEntities.article(type),
                        "name", SpawnableEntities.prettyName(type)));
    }

    private static void retype(Player player, Npc npc, EntityType type) {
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

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.NPCS);
    }
}
