package com.mythicmc.sandboxmc.region;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.Engine;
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

import java.util.ArrayList;
import java.util.function.Consumer;

/**
 * Lists the boxes a region is the union of: click cycles shape, right-click removes. The add tile appends the current
 * {@link RegionTool} selection, shape included (up to {@link HouseRegions#MAX_BOXES}).
 */
public final class RegionBoxesMenu extends ChestMenu {

    private static final String SUBJECT = "region.region-boxes-menu.feedback.subject";

    private final Engine engine;
    private final House house;
    private final Region region;
    private final Consumer<Player> back;

    private final MenuList<RegionBox> list;

    public RegionBoxesMenu(Engine engine, House house, Region region, Consumer<Player> back) {
        super(Strings.text("region.region-boxes-menu.title"));
        this.engine = engine;
        this.house = house;
        this.region = region;
        this.back = back;
        // Resolve each box's index fresh (indexOf) at render and click time so a mutation while the menu is open stays
        // correct.
        this.list = new MenuList<RegionBox>(this, ChestLayouts.INSIDE,
                box -> new ActionButton(() -> renderBox(box), (p, c) -> onBoxClick(p, box, c)));
    }

    @Override
    protected void registerButtons() {
        list.distribute(new ArrayList<>(region.boxes), this::reg);

        reg(size.bottomCenter() - 2, new ActionButton(this::renderAdd, (p, c) -> addSelection(p)));
        reg(size.bottomCenter(), new ActionButton(this::renderBack, (p, c) -> {
            back.accept(p);
        }));
    }

    private ItemStack renderBox(RegionBox box) {
        int index = region.boxes.indexOf(box);
        RegionShape shape = box.effectiveShape();
        Component name = MiniText.mm(Strings.text("region.region-boxes-menu.box.name", "color", shape.color(), "index", index + 1));
        Lore lore = new Lore();
        lore.add(Strings.text("region.region-boxes-menu.box.shape", "shape", shape.label()));
        lore.add(Strings.text("region.region-boxes-menu.box.from", "x", box.minX(), "y", box.minY(), "z", box.minZ()));
        lore.add(Strings.text("region.region-boxes-menu.box.to", "x", box.maxX(), "y", box.maxY(), "z", box.maxZ()));
        lore.add(Strings.text("region.region-boxes-menu.box.volume", "volume", box.volume()));
        lore.addEmpty();
        lore.add(Strings.text("region.region-boxes-menu.box.change-shape"));
        lore.add(Strings.text("region.region-boxes-menu.box.remove"));
        return MenuStack.of(shape.icon(), name, lore);
    }

    private void onBoxClick(Player player, RegionBox box, ButtonClick click) {
        int index = region.boxes.indexOf(box);
        if (index < 0) {
            Sounds.fail(player);
            reopen(player);
            return;
        }
        if (click.isRightClick()) {
            removeBox(player, box, index);
            return;
        }
        // The record is immutable, so replace it in place at its live position.
        RegionBox reshaped = box.withShape(box.effectiveShape().next());
        region.boxes.set(index, reshaped);
        house.regions().save();
        RegionRuntime.refresh(house);
        Msg.changed(player, Msg.SUCCESS, SUBJECT, "region.region-boxes-menu.feedback.shape",
                "region", MiniText.escape(region.name), "index", index + 1,
                "shape", MiniText.escape(reshaped.effectiveShape().label()));
        reopen(player);
    }

    private void removeBox(Player player, RegionBox box, int index) {
        if (region.boxes.size() <= 1) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text("region.region-boxes-menu.remove.last-box"));
            return;
        }
        ItemStack question = new ItemBuilder(Material.TNT)
                .name(Style.DESTRUCTIVE + Strings.text("region.region-boxes-menu.confirm-remove.name"))
                .lore(Style.LORE + Strings.text("region.region-boxes-menu.confirm-remove.lore", "index", index + 1))
                .build();
        new ConfirmMenu(Strings.text("region.region-boxes-menu.confirm-remove.title"), question,
                p -> {
                    region.boxes.remove(box);
                    house.regions().save();
                    RegionRuntime.refresh(house);
                    Sounds.success(p);
                    Msg.changed(p, Msg.WARN, SUBJECT, "region.region-boxes-menu.feedback.removed",
                            "region", MiniText.escape(region.name), "index", index + 1);
                    reopen(p);
                },
                this::reopen).open(player);
    }

    private ItemStack renderAdd() {
        Component name = MiniText.mm(Strings.text("region.region-boxes-menu.add.name"));
        Lore lore = new Lore();
        lore.wrap(Strings.text("region.region-boxes-menu.add.description"));
        lore.addEmpty();
        lore.add(Strings.text("region.region-boxes-menu.add.click"));
        return MenuStack.of(Material.LIME_DYE, name, lore);
    }

    private ItemStack renderBack() {
        Component name = MiniText.mm(Strings.text("region.region-boxes-menu.back.name"));
        return MenuStack.of(Material.ARROW, name, new Lore());
    }

    private void addSelection(Player player) {
        if (region.boxes.size() >= HouseRegions.MAX_BOXES) {
            Sounds.fail(player);
            Msg.fail(player, Strings.text("region.region-boxes-menu.add.max-boxes", "max", HouseRegions.MAX_BOXES));
            reopen(player);
            return;
        }
        RegionBox box = RegionTool.selection(player, house.instance());
        if (box == null) {
            Sounds.fail(player);
            Msg.oops(player, Strings.text("region.region-boxes-menu.add.select-corners"));
            reopen(player);
            return;
        }
        region.boxes.add(box);
        RegionTool.clear(player);
        house.regions().save();
        RegionRuntime.refresh(house);
        Sounds.success(player);
        Msg.changed(player, Msg.SUCCESS, SUBJECT, "region.region-boxes-menu.feedback.added",
                "region", MiniText.escape(region.name), "index", region.boxes.size());
        reopen(player);
    }

    private void reopen(Player player) {
        reload().display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
