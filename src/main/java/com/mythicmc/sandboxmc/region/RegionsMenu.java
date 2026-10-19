package com.mythicmc.sandboxmc.region;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.menu.ConfirmMenu;
import com.mythicmc.sandboxmc.menu.HouseManageMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Paginated list of a house's regions in priority order, top wins: left-click opens, right-click deletes, shift-left
 * and shift-right move a region up and down (that is how priority is set). The create tile turns the {@link
 * RegionTool} selection into the first box. Reached from {@code /regions} (root, no Back) and {@link #openFor(Player)}.
 */
public final class RegionsMenu extends ChestMenu {
    public static final String ICON = "🗺";
    private static final String NAME = "#5EC8D8";

    private final Engine engine;
    private final House house;
    private final Consumer<Player> back;

    private final MenuList<Region> list;

    public RegionsMenu(Engine engine, House house, Consumer<Player> back) {
        super(Strings.text("region.regions-menu.title"));
        this.engine = engine;
        this.house = house;
        this.back = back;
        this.list = new MenuList<Region>(this, ChestLayouts.INSIDE,
                region -> new ActionButton(() -> renderRegion(region), (p, click) -> onRegionClick(p, region, click)))
                .withSearch(r -> r.name);
    }

    public static void openFor(Player player) {
        House house = SandboxServices.editableHouse(player, Capability.SCRIPTING);
        if (house == null) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text("region.regions-menu.error.own-sandbox"));
            return;
        }
        new RegionsMenu(SandboxServices.engine(), house, p -> new HouseManageMenu().open(p)).display(player);
    }

    @Override
    protected void registerButtons() {
        list.distribute(new ArrayList<>(house.regions().ordered()), this::reg);

        reg(size.bottomCenter() - 3, new ActionButton(RegionTool::pickupTile, (p, click) -> {
            RegionTool.give(p);
            p.closeInventory();
        }));
        reg(size.bottomCenter() - 2, new ActionButton(this::renderCreate, (p, click) -> promptCreate(p)));

        if (back != null) {
            reg(size.bottomCenter() - 1, new ActionButton(this::renderBack, (p, click) -> {
                back.accept(p);
            }));
        }
        reg(size.bottomCenter(), new com.mythicmc.sandboxmc.build.menu.CloseButton());
    }

    private ItemStack renderRegion(Region region) {
        Component name = MiniText.mm(Strings.text("region.regions-menu.region.name", "color", NAME, "name", region.name));

        Lore lore = new Lore();
        lore.add(region.boxes.size() == 1
                ? Strings.text("region.regions-menu.region.boxes.one", "count", region.boxes.size())
                : Strings.text("region.regions-menu.region.boxes.many", "count", region.boxes.size()));
        List<Region> order = house.regions().ordered();
        lore.add(Strings.text("region.regions-menu.region.priority", "rank", order.indexOf(region) + 1));
        lore.add(Strings.text("region.regions-menu.region.properties", "count", region.properties.size()));
        if (!region.active()) {
            lore.add(Strings.text("region.regions-menu.region.inactive"));
        }
        lore.addEmpty();
        lore.add(Strings.text("region.regions-menu.region.delete"));
        lore.add(Strings.text("region.regions-menu.region.manage"));
        if (order.size() > 1) {
            lore.add(Strings.text("region.regions-menu.region.shift-up"));
            lore.add(Strings.text("region.regions-menu.region.shift-down"));
        }

        return MenuStack.of(Material.FILLED_MAP, name, lore);
    }

    private void onRegionClick(Player player, Region region, ButtonClick click) {
        if (!house.regions().contains(region.name)) {
            Sounds.fail(player);
            reopen(player);
            return;
        }
        if (click.isSneakClick()) {
            move(player, region, click.isRightClick() ? 1 : -1);
            return;
        }
        if (click.isRightClick()) {
            confirmDelete(player, region);
            return;
        }
        new RegionMenu(engine, house, region, this::reopen).display(player);
    }

    private void move(Player player, Region region, int dir) {
        if (!house.regions().move(region, dir)) {
            Sounds.fail(player);
            return;
        }
        RegionRuntime.refresh(house);
        Msg.changed(player, Msg.SUCCESS, "region.regions-menu.feedback.subject", "region.regions-menu.feedback.moved",
                "region", MiniText.escape(region.name), "rank", house.regions().ordered().indexOf(region) + 1);
        reopen(player);
    }

    private void confirmDelete(Player player, Region region) {
        ItemStack question = new ItemBuilder(Material.TNT)
                .name(Style.DESTRUCTIVE + Strings.text("region.regions-menu.confirm-delete.name"))
                .lore(Style.LORE + Strings.text("region.regions-menu.confirm-delete.line1", "name", NAME + region.name),
                        Style.LORE + Strings.text("region.regions-menu.confirm-delete.line2"))
                .build();
        new ConfirmMenu(Strings.text("region.regions-menu.confirm-delete.title"), question,
                p -> {
                    house.regions().remove(region.name);
                    RegionRuntime.refresh(house);
                    AuditLog.record(house, p, AuditAction.REGION_DELETED, region.name, null);
                    Sounds.success(p);
                    Msg.changed(p, Msg.WARN, "region.regions-menu.feedback.subject",
                            "region.regions-menu.feedback.deleted", "region", MiniText.escape(region.name));
                    reopen(p);
                },
                this::reopen).open(player);
    }

    private ItemStack renderCreate() {
        Component name = MiniText.mm(Strings.text("region.regions-menu.create.name"));

        Lore lore = new Lore();
        lore.wrap(Strings.text("region.regions-menu.create.description"));
        lore.addEmpty();
        lore.add(Strings.text("region.regions-menu.create.click"));

        return MenuStack.of(Material.LIME_DYE, name, lore);
    }

    private ItemStack renderBack() {
        Component name = MiniText.mm(Strings.text("region.regions-menu.back.name"));
        return MenuStack.of(Material.ARROW, name, new Lore());
    }

    private void promptCreate(Player player) {
        if (house.regions().atMax()) {
            Sounds.fail(player);
            Msg.fail(player, Strings.text("region.regions-menu.error.max-regions", "max", HouseRegions.MAX_REGIONS));
            reopen(player);
            return;
        }
        RegionBox box = RegionTool.selection(player, house.instance());
        if (box == null) {
            Sounds.fail(player);
            Msg.oops(player, Strings.text("region.regions-menu.error.select-corners"));
            reopen(player);
            return;
        }
        SignUX.display(player, SignUX.inputLines(Strings.text("region.regions-menu.sign.name")), inputs -> {
            String trimmed = inputs[0].trim();
            if (trimmed.isEmpty()) {
                Sounds.fail(player);
                reopen(player);
                return;
            }
            if (house.regions().contains(trimmed)) {
                Sounds.fail(player);
                Msg.fail(player, Strings.text("region.regions-menu.error.duplicate-name", "name", trimmed));
                reopen(player);
                return;
            }
            Region region = house.regions().create(trimmed);
            if (region == null) {
                Sounds.fail(player);
                reopen(player);
                return;
            }
            region.boxes.add(box);
            RegionTool.clear(player);
            AuditLog.record(house, player, AuditAction.REGION_CREATED, trimmed, null);
            house.regions().save();
            RegionRuntime.refresh(house);
            Sounds.success(player);
            Msg.changed(player, Msg.SUCCESS, "region.regions-menu.feedback.subject",
                    "region.regions-menu.feedback.created", "region", MiniText.escape(trimmed));
            new RegionMenu(engine, house, region, this::reopen).display(player);
        });
    }

    private void reopen(Player player) {
        reload().display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
