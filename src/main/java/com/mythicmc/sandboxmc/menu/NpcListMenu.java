package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.house.EntitySnapshot;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.hologram.HologramEntity;
import com.mythicmc.sandboxmc.house.StoredNpcStore;
import com.mythicmc.sandboxmc.npc.EntityPickup;
import com.mythicmc.sandboxmc.npc.Npc;
import com.mythicmc.sandboxmc.npc.SpawnableEntities;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.text.Text;
import net.kyori.adventure.text.Component;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.LivingEntity;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;

public final class NpcListMenu extends ChestMenu {

    public record Entry(Npc live, StoredNpcStore.StoredNpc stored) {
        static Entry live(Npc npc) {
            return new Entry(npc, null);
        }

        static Entry stored(StoredNpcStore.StoredNpc record) {
            return new Entry(null, record);
        }

        boolean isStored() {
            return stored != null;
        }
    }

    private final List<Entry> entries;
    private final MenuList<Entry> menuList;
    private final java.util.Map<String, HologramEntity> links;

    public static void openFor(Player player) {
        if (SandboxServices.editableHouse(player, Capability.NPCS) == null) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text("menu.npc-list-menu.not-owner"));
            return;
        }
        new NpcListMenu(entriesIn(player), HologramEntity.linksIn(player.getInstance())).open(player);
    }

    private NpcListMenu(List<Entry> entries, java.util.Map<String, HologramEntity> links) {
        super(Strings.text("menu.npc-list-menu.title"));
        this.entries = entries;
        this.links = links;
        this.menuList = new MenuList<>(this, ChestLayouts.INSIDE, this::row);
        setTitleFunction(p -> menuList.titleWithPages(MiniText.mm(Strings.text("menu.npc-list-menu.title"))));
    }

    public void open(Player player) {
        display(player);
    }

    private static List<Entry> entriesIn(Player player) {
        Instance instance = player.getInstance();
        if (instance == null) {
            return List.of();
        }
        List<Entry> entries = new ArrayList<>();
        instance.getEntities().stream()
                .filter(entity -> entity instanceof Npc)
                .map(entity -> Entry.live((Npc) entity))
                .forEach(entries::add);
        House house = SandboxServices.houses().byInstance(instance);
        if (house != null) {
            for (StoredNpcStore.StoredNpc record : house.storedNpcs().all()) {
                entries.add(Entry.stored(record));
            }
        }
        return entries;
    }

    @Override
    protected void registerButtons() {
        menuList.distribute(new ArrayList<>(entries), this::reg);

        reg(size.bottomCenter() - 1, new TileButton(backTile(),
                player -> new HouseManageMenu().open(player)));

        reg(size.bottomCenter(), new TileButton(MenuBar.close(), Player::closeInventory));

        reg(size.bottomCenter() + 1, new TileButton(createTile(),
                player -> { new CreateNpcMenu(0, "").open(player); }));
    }

    private ChestButton row(Entry entry) {
        return entry.isStored() ? storedRow(entry.stored()) : liveRow(entry.live());
    }

    private ChestButton liveRow(Npc npc) {
        Material icon = SpawnableEntities.icon(npc.getEntityType());
        String pretty = SpawnableEntities.prettyName(npc.getEntityType());
        // A linked hologram is the NPC's visible name, so the row is titled by its first line; links are resolved once
        // per menu.
        HologramEntity linked = npc.engineId() == null ? null : links.get(npc.engineId());
        List<String> holo = linked == null ? List.of() : linked.hologram().lines();
        Component name = holo.isEmpty() ? MiniText.mm("<white>" + pretty) : Text.color(holo.get(0));
        Pos pos = npc.getPosition();

        Lore lore = new Lore();
        lore.add(Strings.text("menu.npc-list-menu.type-label", "type", pretty));
        lore.add(Strings.text("menu.npc-list-menu.live.at", "x", round(pos.x()), "y", round(pos.y()), "z", round(pos.z())));
        lore.addEmpty();
        lore.add(Strings.text("menu.npc-list-menu.live.edit-cta"));
        lore.add(Strings.text("menu.npc-list-menu.live.teleport-cta"));

        ItemStack item = MenuStack.of(icon != null ? icon : Material.VILLAGER_SPAWN_EGG, name, lore);
        return new TileButton(item,
                player -> { new NpcEditMenu(npc).open(player); },
                player -> { Sounds.success(player); player.closeInventory(); player.teleport(npc.getPosition()); });
    }

    private ChestButton storedRow(StoredNpcStore.StoredNpc record) {
        EntitySnapshot snapshot = record.snapshot();
        EntityType type = EntityType.fromKey(snapshot.type());
        Material icon = type != null ? SpawnableEntities.icon(type) : null;
        String pretty = type != null ? SpawnableEntities.prettyName(type) : Strings.text("menu.npc-list-menu.stored.unknown-type");
        List<String> holo = snapshot.npc() != null ? snapshot.npc().hologramLines() : null;
        Component name = (holo == null || holo.isEmpty()) ? MiniText.mm("<white>" + pretty) : Text.color(holo.get(0));

        Lore lore = new Lore();
        lore.add(Strings.text("menu.npc-list-menu.type-label", "type", pretty));
        lore.addEmpty();
        lore.add(Strings.text("menu.npc-list-menu.stored.picked-up"));
        lore.wrap(Strings.text("menu.npc-list-menu.stored.held-description"));
        lore.wrap(Strings.text("menu.npc-list-menu.stored.kept-safe"));
        lore.addEmpty();
        lore.add(Strings.text("menu.npc-list-menu.stored.place-cta"));

        ItemStack item = MenuStack.of(icon != null ? icon : Material.VILLAGER_SPAWN_EGG)
                .hideFlags().name(name).lore(lore).glowing().build();
        return new TileButton(item, player -> recover(player, record),
                player -> recover(player, record));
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
            new NpcListMenu(entriesIn(player), HologramEntity.linksIn(player.getInstance())).open(player);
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

    private ItemStack createTile() {
        Component name = MiniText.mm(Strings.text("menu.npc-list-menu.create.name"));
        Lore lore = new Lore();
        lore.wrap(Strings.text("menu.npc-list-menu.create.description"));
        lore.addEmpty();
        lore.add(Strings.text("menu.npc-list-menu.create.cta"));
        return MenuStack.of(Material.VILLAGER_SPAWN_EGG, name, lore);
    }

    private ItemStack backTile() {
        Lore lore = new Lore();
        lore.add(Strings.text("menu.npc-list-menu.back.description"));
        return MenuStack.of(Material.ARROW, MiniText.mm(Strings.text("menu.npc-list-menu.back.name")), lore);
    }

    private static String round(double value) {
        return String.format("%.1f", value);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.NPCS);
    }
}
