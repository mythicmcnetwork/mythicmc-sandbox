package com.mythicmc.sandboxmc.region;

import module java.base;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.builtin.StaticButton;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.Behaviour;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.engine.TriggerType;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.menu.ConfirmMenu;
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

/**
 * Manages one {@link Region}. An overview on top; shape, properties and behaviours across the middle, each
 * summarising what is configured; rename, back, close and delete along the bottom, delete kept apart at the far end.
 * Priority is the region's place in {@link RegionsMenu}. Everything mutates the live region in place and saves.
 */
public final class RegionMenu extends ChestMenu {

    private static final String P = "region.region-menu.";
    private static final String SUBJECT = P + "feedback.subject";
    private static final int ROWS_SHOWN = 4;

    private final Engine engine;
    private final House house;
    private final Region region;
    private final Consumer<Player> back;

    public RegionMenu(Engine engine, House house, Region region, Consumer<Player> back) {
        super(Strings.text(P + "title", "name", region.name), ChestSize.FIVE);
        this.engine = engine;
        this.house = house;
        this.region = region;
        this.back = back;
    }

    private void reopen(Player player) {
        new RegionMenu(engine, house, region, back).display(player);
    }

    @Override
    protected void registerButtons() {
        reg(4, new StaticButton(renderOverview()));

        reg(20, new ActionButton(this::renderShape, (p, c) ->
                new RegionBoxesMenu(engine, house, region, this::reopen).display(p)));
        reg(22, new ActionButton(this::renderProperties, (p, c) ->
                new RegionPropertiesMenu(engine, house, region, this::reopen).display(p)));
        reg(24, new ActionButton(this::renderBehaviours, (p, c) ->
                new RegionBehavioursMenu(engine, house, region, this::reopen).display(p)));

        reg(size.minus(8), new ActionButton(this::renderRename, (p, c) -> promptRename(p)));
        reg(size.bottomCenter() - 1, new ActionButton(this::renderBack, (p, c) -> back.accept(p)));
        reg(size.bottomCenter(), new ActionButton(this::renderClose, (p, c) -> p.closeInventory()));
        reg(size.last(), new ActionButton(this::renderDelete, (p, c) -> confirmDelete(p)));
    }

    private long volume() {
        return region.boxes.stream().mapToLong(RegionBox::volume).sum();
    }

    private ItemStack renderOverview() {
        Lore lore = new Lore();
        lore.add(Strings.text(region.active() ? P + "overview.active" : P + "overview.off"));
        lore.add(Strings.text(P + "overview.boxes", "count", region.boxes.size(), "volume", volume()));
        long inside = house.instance() == null ? 0
                : house.instance().getPlayers().stream().filter(p -> region.contains(p.getPosition())).count();
        lore.add(Strings.text(P + "overview.inside", "count", inside));
        return MenuStack.of(Material.FILLED_MAP,
                MiniText.mm(Strings.text(P + "overview.name", "name", MiniText.escape(region.name))), lore);
    }

    private ItemStack renderShape() {
        Lore lore = new Lore();
        lore.wrap(Strings.text(P + "shape.description"));
        lore.addEmpty();
        for (int i = 0; i < Math.min(ROWS_SHOWN, region.boxes.size()); i++) {
            RegionBox box = region.boxes.get(i);
            lore.add(Strings.text(P + "shape.row", "index", i + 1, "color", box.effectiveShape().color(),
                    "shape", box.effectiveShape().label(), "x", box.maxX() - box.minX() + 1,
                    "y", box.maxY() - box.minY() + 1, "z", box.maxZ() - box.minZ() + 1));
        }
        addMore(lore, region.boxes.size());
        lore.add(Strings.text(P + "shape.volume", "volume", volume()));
        lore.addEmpty();
        lore.add(Strings.text(P + "open"));
        return MenuStack.of(Material.SCAFFOLDING, MiniText.mm(Strings.text(P + "shape.name")), lore);
    }

    private ItemStack renderProperties() {
        Lore lore = new Lore();
        lore.wrap(Strings.text(P + "properties.description"));
        lore.addEmpty();
        List<RegionProperty> set = Arrays.stream(RegionProperty.values())
                .filter(p -> region.saved(p) != null).toList();
        if (set.isEmpty()) {
            lore.add(Strings.text(P + "properties.none"));
        }
        for (int i = 0; i < Math.min(ROWS_SHOWN, set.size()); i++) {
            RegionProperty property = set.get(i);
            lore.add(Strings.text(P + "row", "label", property.label(),
                    "value", RegionCategoryMenu.valueText(property, region.saved(property))));
        }
        addMore(lore, set.size());
        if (!region.live.isEmpty()) {
            lore.add(Strings.text(P + "properties.live", "count", region.live.size()));
        }
        lore.addEmpty();
        lore.add(Strings.text(P + "open"));
        return MenuStack.of(Material.COMPARATOR, MiniText.mm(Strings.text(P + "properties.name")), lore);
    }

    private ItemStack renderBehaviours() {
        Lore lore = new Lore();
        lore.wrap(Strings.text(P + "behaviours.description"));
        lore.addEmpty();
        Map<String, Integer> byTrigger = new LinkedHashMap<>();
        for (Behaviour behaviour : region.behaviours) {
            byTrigger.merge(triggerName(behaviour), 1, Integer::sum);
        }
        if (byTrigger.isEmpty()) {
            lore.add(Strings.text(P + "behaviours.none"));
        }
        List<Map.Entry<String, Integer>> rows = List.copyOf(byTrigger.entrySet());
        for (int i = 0; i < Math.min(ROWS_SHOWN, rows.size()); i++) {
            lore.add(Strings.text(P + "behaviours.row", "trigger", MiniText.escape(rows.get(i).getKey()),
                    "count", rows.get(i).getValue()));
        }
        addMore(lore, rows.size());
        lore.addEmpty();
        lore.add(Strings.text(P + "open"));
        return MenuStack.of(Material.COMMAND_BLOCK, MiniText.mm(Strings.text(P + "behaviours.name")), lore);
    }

    private String triggerName(Behaviour behaviour) {
        if (behaviour.trigger == null) {
            return Strings.text("region.region-behaviours-menu.trigger.none");
        }
        TriggerType type = engine == null ? null : engine.trigger(behaviour.trigger.typeId);
        return type != null ? type.displayName() : behaviour.trigger.typeId;
    }

    private static void addMore(Lore lore, int total) {
        if (total > ROWS_SHOWN) {
            lore.add(Strings.text(P + "more", "count", total - ROWS_SHOWN));
        }
    }

    private ItemStack renderRename() {
        Lore lore = new Lore();
        lore.add(Strings.text(P + "rename.current", "name", MiniText.escape(region.name)));
        lore.addEmpty();
        lore.add(Strings.text(P + "rename.click"));
        return MenuStack.of(Material.NAME_TAG, MiniText.mm(Strings.text(P + "rename.name")), lore);
    }

    private ItemStack renderBack() {
        return MenuStack.of(Material.ARROW, MiniText.mm(Strings.text(P + "back.name")), new Lore());
    }

    private ItemStack renderClose() {
        return MenuStack.of(Material.BARRIER, MiniText.mm(Strings.text(P + "close.name")), new Lore());
    }

    private ItemStack renderDelete() {
        Lore lore = new Lore();
        lore.wrap(Strings.text(P + "delete.description"));
        lore.addEmpty();
        lore.add(Strings.text(P + "delete.click"));
        return MenuStack.of(Material.TNT, MiniText.mm(Strings.text(P + "delete.name")), lore);
    }

    private void promptRename(Player player) {
        SignUX.display(player, SignUX.inputLines(Strings.text(P + "sign.new-name")), inputs -> {
            String trimmed = inputs[0].trim();
            String was = region.name;
            if (trimmed.isEmpty() || !house.regions().rename(was, trimmed)) {
                Sounds.fail(player);
                Msg.oops(player, Strings.text(P + "error.rename"));
                reopen(player);
                return;
            }
            Sounds.success(player);
            Msg.changed(player, Msg.SUCCESS, SUBJECT, P + "feedback.renamed",
                    "old", MiniText.escape(was), "region", MiniText.escape(trimmed));
            reopen(player);
        });
    }

    private void confirmDelete(Player player) {
        ItemStack question = new ItemBuilder(Material.TNT)
                .name(Style.DESTRUCTIVE + Strings.text(P + "confirm-delete.name"))
                .lore(Style.LORE + Strings.text(P + "confirm-delete.line1", "name", region.name),
                        Style.LORE + Strings.text(P + "confirm-delete.line2"))
                .build();
        new ConfirmMenu(Strings.text(P + "confirm-delete.title"), question,
                p -> {
                    house.regions().remove(region.name);
                    RegionRuntime.refresh(house);
                    AuditLog.record(house, p, AuditAction.REGION_DELETED, region.name, null);
                    Sounds.success(p);
                    Msg.changed(p, Msg.WARN, SUBJECT, P + "feedback.deleted",
                            "region", MiniText.escape(region.name));
                    back.accept(p);
                },
                this::reopen).open(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
