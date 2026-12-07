package com.mythicmc.sandboxmc.menu;

import module java.base;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.text.Text;
import com.mythicmc.sandboxmc.hologram.HologramEntity;
import com.mythicmc.sandboxmc.house.EntitySnapshot;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.StoredNpcStore;
import com.mythicmc.sandboxmc.npc.EntityPickup;
import com.mythicmc.sandboxmc.npc.Npc;
import com.mythicmc.sandboxmc.npc.SpawnableEntities;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.LivingEntity;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.Material;

/** Every NPC in the sandbox: the live ones, and the ones picked up into an item, which can be placed back from here. */
public final class NpcListMenu extends ChestMenu {

    private sealed interface Entry {
        record Live(Npc npc) implements Entry {}

        record Stored(StoredNpcStore.StoredNpc record) implements Entry {}
    }

    private final List<Entry> entries;
    private final Map<String, HologramEntity> links;
    private final MenuList<Entry> list = new MenuList<>(this, ChestLayouts.INSIDE, entry -> switch (entry) {
        case Entry.Live live -> liveRow(live.npc());
        case Entry.Stored stored -> storedRow(stored.record());
    });

    private NpcListMenu(Player player) {
        super(Strings.text("menu.npc-list-menu.title"));
        this.entries = entriesIn(player.getInstance());
        this.links = HologramEntity.linksIn(player.getInstance());
        setTitleFunction(p -> list.titleWithPages(MiniText.mm(Strings.text("menu.npc-list-menu.title"))));
    }

    public static void openFor(Player player) {
        if (SandboxServices.editableHouse(player, Capability.NPCS) == null) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text("menu.npc-list-menu.not-owner"));
            return;
        }
        new NpcListMenu(player).display(player);
    }

    private static List<Entry> entriesIn(Instance instance) {
        if (instance == null) {
            return List.of();
        }
        List<Entry> entries = new ArrayList<>();
        for (var entity : instance.getEntities()) {
            if (entity instanceof Npc npc) {
                entries.add(new Entry.Live(npc));
            }
        }
        House house = SandboxServices.houses().byInstance(instance);
        if (house != null) {
            house.storedNpcs().all().forEach(record -> entries.add(new Entry.Stored(record)));
        }
        return entries;
    }

    @Override
    protected void registerButtons() {
        list.distribute(entries, this::reg);
        reg(size.bottomCenter() - 1, new TileButton(MenuBar.tile(Material.ARROW, Strings.text("menu.npc-list-menu.back.name"),
                MenuBar.lines(Strings.text("menu.npc-list-menu.back.description"))), p -> new HouseManageMenu().open(p)));
        reg(size.bottomCenter(), new TileButton(MenuBar.close(), Player::closeInventory));
        reg(size.bottomCenter() + 1, new TileButton(MenuBar.tile(Material.VILLAGER_SPAWN_EGG,
                Strings.text("menu.npc-list-menu.create.name"),
                MenuBar.wrapped(Strings.text("menu.npc-list-menu.create.description"), "",
                        Strings.text("menu.npc-list-menu.create.cta"))),
                p -> new NpcTypeMenu(new NpcTypeMenu.Purpose.Create(), "").display(p)));
    }

    private TileButton liveRow(Npc npc) {
        Material icon = SpawnableEntities.icon(npc.getEntityType());
        String pretty = SpawnableEntities.prettyName(npc.getEntityType());
        // A linked hologram is the NPC's visible name, so the row is titled by its first line; links are resolved once
        // per menu.
        HologramEntity linked = npc.engineId() == null ? null : links.get(npc.engineId());
        Pos pos = npc.getPosition();
        Lore lore = MenuBar.lines(Strings.text("menu.npc-list-menu.type-label", "type", pretty),
                Strings.text("menu.npc-list-menu.live.at", "x", round(pos.x()), "y", round(pos.y()), "z", round(pos.z())),
                "", Strings.text("menu.npc-list-menu.live.edit-cta"), Strings.text("menu.npc-list-menu.live.teleport-cta"));
        return new TileButton(MenuStack.of(icon != null ? icon : Material.VILLAGER_SPAWN_EGG,
                name(linked == null ? null : linked.hologram().lines(), pretty), lore),
                player -> new NpcEditMenu(npc).open(player),
                player -> {
                    Sounds.success(player);
                    player.closeInventory();
                    player.teleport(npc.getPosition());
                });
    }

    private TileButton storedRow(StoredNpcStore.StoredNpc record) {
        EntitySnapshot snapshot = record.snapshot();
        EntityType type = EntityType.fromKey(snapshot.type());
        Material icon = type != null ? SpawnableEntities.icon(type) : null;
        String pretty = type != null ? SpawnableEntities.prettyName(type) : Strings.text("menu.npc-list-menu.stored.unknown-type");
        Lore lore = MenuBar.lines(Strings.text("menu.npc-list-menu.type-label", "type", pretty), "",
                        Strings.text("menu.npc-list-menu.stored.picked-up"))
                .wrap(Strings.text("menu.npc-list-menu.stored.held-description"))
                .wrap(Strings.text("menu.npc-list-menu.stored.kept-safe"))
                .addEmpty()
                .add(Strings.text("menu.npc-list-menu.stored.place-cta"));
        return TileButton.any(MenuStack.of(icon != null ? icon : Material.VILLAGER_SPAWN_EGG).hideFlags()
                        .name(name(snapshot.npc() != null ? snapshot.npc().hologramLines() : null, pretty))
                        .lore(lore).glowing().build(),
                player -> recover(player, record));
    }

    private static Component name(List<String> hologram, String pretty) {
        return hologram == null || hologram.isEmpty() ? MiniText.mm("<white>" + pretty) : Text.color(hologram.getFirst());
    }

    private void recover(Player player, StoredNpcStore.StoredNpc record) {
        House house = SandboxServices.editableHouse(player, Capability.NPCS);
        if (house == null) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text("menu.npc-list-menu.not-owner"));
            return;
        }
        if (!house.storedNpcs().remove(record.id())) {
            // Already recovered (item placed, or another click won the race): just refresh.
            Sounds.fail(player);
            Msg.fail(player, Strings.text("menu.npc-list-menu.already-recovered"));
            new NpcListMenu(player).display(player);
            return;
        }
        LivingEntity entity = record.snapshot().toLivingEntity();
        if (entity == null) {
            Sounds.fail(player);
            Msg.fail(player, Strings.text("menu.npc-list-menu.unreadable"));
            return;
        }
        EntityPickup.place(entity, house.instance(), player.getPosition());
        AuditLog.record(house, player, AuditAction.NPC_CREATED,
                Strings.text("menu.npc-list-menu.recover.audit-target"),
                Strings.text("menu.npc-list-menu.recover.audit-detail"));
        player.closeInventory();
        Sounds.success(player);
        Msg.banner(player, Msg.SUCCESS, Strings.text("menu.npc-list-menu.recover.banner-subject"),
                Strings.text("menu.npc-list-menu.recover.banner-detail"));
    }

    private static String round(double value) {
        return String.format("%.1f", value);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.NPCS);
    }
}
