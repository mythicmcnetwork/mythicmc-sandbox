package com.mythicmc.sandboxmc.region;

import module java.base;

import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

/** The property categories of one region, each tile summarising what is set in it. */
public final class RegionPropertiesMenu extends ChestMenu {

    private static final int[] SLOTS = {11, 13, 15, 20, 22, 24};
    private static final String SUBJECT = "region.region-properties-menu.feedback.subject";

    private final Engine engine;
    private final House house;
    private final Region region;
    private final Consumer<Player> back;

    public RegionPropertiesMenu(Engine engine, House house, Region region, Consumer<Player> back) {
        super(Strings.text("region.region-properties-menu.title"), ChestSize.FIVE);
        this.engine = engine;
        this.house = house;
        this.region = region;
        this.back = back;
    }

    @Override
    protected void registerButtons() {
        PropertyCategory[] categories = PropertyCategory.values();
        for (int i = 0; i < categories.length; i++) {
            PropertyCategory category = categories[i];
            reg(SLOTS[i], new ActionButton(() -> renderCategory(category), (p, c) ->
                    new RegionCategoryMenu(engine, house, region, category, this::reopen).display(p)));
        }
        reg(size.bottomCenter(), new ActionButton(this::renderBack, (p, c) -> back.accept(p)));
        if (!region.live.isEmpty()) {
            reg(size.last(), new ActionButton(this::renderClearLive, (p, c) -> clearLive(p)));
        }
    }

    private ItemStack renderCategory(PropertyCategory category) {
        Lore lore = new Lore();
        lore.wrap("<gray>" + category.description());
        List<String> rows = new ArrayList<>();
        for (RegionProperty property : RegionProperty.in(category)) {
            String value = region.saved(property);
            if (value != null) {
                rows.add(Strings.text("region.region-properties-menu.category.row",
                        "label", property.label(), "value", RegionCategoryMenu.valueText(property, value)));
            }
        }
        lore.addEmpty();
        if (rows.isEmpty()) {
            lore.add(Strings.text("region.region-properties-menu.category.none"));
        } else {
            rows.forEach(lore::add);
        }
        lore.addEmpty();
        lore.add(Strings.text("region.region-properties-menu.category.click"));
        return MenuStack.of(category.icon(), MiniText.mm(Strings.text("region.region-properties-menu.category.name",
                "color", category.color(), "glyph", category.glyph(), "label", category.label())), lore);
    }

    private ItemStack renderBack() {
        return MenuStack.of(Material.ARROW, MiniText.mm(Strings.text("region.region-properties-menu.back.name")),
                new Lore());
    }

    private ItemStack renderClearLive() {
        Lore lore = new Lore();
        lore.wrap(Strings.text("region.region-properties-menu.clear-live.description"));
        lore.addEmpty();
        for (RegionProperty property : RegionProperty.values()) {
            String live = region.liveValue(property);
            if (live != null) {
                lore.add(Strings.text("region.region-properties-menu.category.row", "label", property.label(),
                        "value", RegionCategoryMenu.valueText(property, Region.LIVE_DEFAULT.equals(live) ? null : live)));
            }
        }
        lore.addEmpty();
        lore.add(Strings.text("region.region-properties-menu.clear-live.click"));
        return MenuStack.of(Material.MILK_BUCKET,
                MiniText.mm(Strings.text("region.region-properties-menu.clear-live.name")), lore);
    }

    private void clearLive(Player player) {
        region.live.clear();
        RegionRuntime.refresh(house);
        Msg.changed(player, Msg.WARN, SUBJECT, "region.region-properties-menu.feedback.cleared-live",
                "region", MiniText.escape(region.name));
        reopen(player);
    }

    private void reopen(Player player) {
        new RegionPropertiesMenu(engine, house, region, back).display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
