package com.mythicmc.sandboxmc.region;

import module java.base;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

/**
 * The properties of one category on one region. Toggles and choices cycle through Default and their options (left
 * forward, right back), Active is a plain toggle, numbers and text take a sign and right-click back to Default. Every
 * change saves and re-applies to the players inside at once.
 */
public final class RegionCategoryMenu extends ChestMenu {

    private static final String P = "region.region-category-menu.";
    private static final int MAX_SHOWN_TEXT = 28;

    private final Engine engine;
    private final House house;
    private final Region region;
    private final PropertyCategory category;
    private final Consumer<Player> back;
    private final MenuList<RegionProperty> list;

    public RegionCategoryMenu(Engine engine, House house, Region region, PropertyCategory category,
                              Consumer<Player> back) {
        super(Strings.text(P + "title", "category", category.label()));
        this.engine = engine;
        this.house = house;
        this.region = region;
        this.category = category;
        this.back = back;
        this.list = new MenuList<RegionProperty>(this, ChestLayouts.INSIDE,
                property -> new ActionButton(() -> render(property), (p, c) -> click(p, property, c)));
    }

    @Override
    protected void registerButtons() {
        list.distribute(RegionProperty.in(category), this::reg);
        reg(size.bottomCenter(), new ActionButton(
                () -> MenuStack.of(Material.ARROW, MiniText.mm(Strings.text(P + "back.name")), new Lore()),
                (p, c) -> back.accept(p)));
    }

    /** A value as menu text, coloured by meaning; null is Default. */
    static String valueText(RegionProperty property, String value) {
        if (value == null) {
            return Strings.text("region.property-value.default");
        }
        return switch (property.kind()) {
            case TOGGLE, SWITCH -> (RegionProperty.ON.equals(value) ? "<green>" : "<red>") + property.optionLabel(value);
            case CHOICE, NUMBER -> "<aqua>" + property.optionLabel(value);
            case TEXT -> "<aqua>" + MiniText.escape(value.length() > MAX_SHOWN_TEXT
                    ? value.substring(0, MAX_SHOWN_TEXT) + "..." : value);
        };
    }

    private ItemStack render(RegionProperty property) {
        Lore lore = new Lore();
        lore.wrap("<gray>" + property.description());
        lore.addEmpty();
        String saved = region.saved(property);
        switch (property.kind()) {
            case SWITCH -> {
                boolean on = !RegionProperty.OFF.equals(saved);
                lore.add(Strings.text(on ? P + "state.on" : P + "state.off"));
                addLive(lore, property);
                lore.addEmpty();
                lore.add(Strings.text(P + "toggle"));
                var item = MenuStack.of(property.icon()).hideFlags().name(name(property)).lore(lore);
                return on ? item.glowing().build() : item.build();
            }
            case TOGGLE, CHOICE -> {
                List<String> stops = stops(property);
                for (String stop : stops) {
                    String label = stop == null ? Strings.text("region.property-value.default-label")
                            : property.optionLabel(stop);
                    lore.add(Strings.text(Objects.equals(stop, saved) ? P + "option.selected" : P + "option.unselected",
                            "label", label));
                }
                addLive(lore, property);
                lore.addEmpty();
                if (saved == null) {
                    lore.add(Strings.text(P + "cycle"));
                } else {
                    lore.add(Strings.text(P + "cycle-back"));
                    lore.add(Strings.text(P + "cycle-forward"));
                }
            }
            case NUMBER, TEXT -> {
                lore.add(Strings.text(P + "value", "value", valueText(property, saved)));
                addLive(lore, property);
                lore.addEmpty();
                if (saved != null) {
                    lore.add(Strings.text(P + "reset"));
                    lore.add(Strings.text(P + "set-paired"));
                } else {
                    lore.add(Strings.text(P + "set"));
                }
            }
        }
        return MenuStack.of(property.icon(), name(property), lore);
    }

    private static net.kyori.adventure.text.Component name(RegionProperty property) {
        return MiniText.mm(Strings.text(P + "name", "label", property.label()));
    }

    private void addLive(Lore lore, RegionProperty property) {
        String live = region.liveValue(property);
        if (live != null) {
            lore.add(Strings.text(P + "live", "value",
                    valueText(property, Region.LIVE_DEFAULT.equals(live) ? null : live)));
        }
    }

    /** Default (null) first, then every option. */
    private static List<String> stops(RegionProperty property) {
        List<String> stops = new ArrayList<>();
        stops.add(null);
        stops.addAll(property.options());
        return stops;
    }

    private void click(Player player, RegionProperty property, ButtonClick click) {
        String saved = region.saved(property);
        switch (property.kind()) {
            case SWITCH -> apply(player, property, RegionProperty.OFF.equals(saved) ? null : RegionProperty.OFF);
            case TOGGLE, CHOICE -> {
                List<String> stops = stops(property);
                int at = Math.max(0, stops.indexOf(saved));
                int step = click.isRightClick() && saved != null ? -1 : 1;
                apply(player, property, stops.get(Math.floorMod(at + step, stops.size())));
            }
            case NUMBER, TEXT -> {
                if (click.isRightClick()) {
                    if (saved == null) {
                        Sounds.fail(player);
                        return;
                    }
                    apply(player, property, null);
                } else {
                    prompt(player, property);
                }
            }
        }
    }

    private void prompt(Player player, RegionProperty property) {
        String saved = region.saved(property);
        String[] lines = property.kind() == RegionProperty.Kind.NUMBER
                ? SignUX.inputLines(property.label(), property.min(), property.max())
                : SignUX.inputLines(property.label(), Strings.text(P + "sign.text"));
        if (saved != null && property.kind() == RegionProperty.Kind.NUMBER) {
            lines[0] = saved;
        }
        SignUX.display(player, lines, inputs -> {
            String raw = inputs[0].trim();
            if (raw.isEmpty()) {
                reopen(player);
                return;
            }
            String value;
            try {
                value = property.normalize(raw);
            } catch (IllegalArgumentException e) {
                Sounds.fail(player);
                Msg.oops(player, Strings.text(property.kind() == RegionProperty.Kind.NUMBER
                        ? P + "error.number" : P + "error.text", "min", RegionProperty.formatNumber(property.min()),
                        "max", RegionProperty.formatNumber(property.max()), "length", RegionProperty.MAX_TEXT));
                reopen(player);
                return;
            }
            Sounds.success(player);
            apply(player, property, value);
        });
    }

    private void apply(Player player, RegionProperty property, String value) {
        region.set(property, value);
        house.regions().save();
        RegionRuntime.refresh(house);
        Msg.changed(player, value == null ? Msg.WARN : Msg.SUCCESS, "region.region-category-menu.feedback.subject",
                P + "feedback.set", "region", MiniText.escape(region.name), "property", property.label(),
                "value", valueText(property, value));
        reopen(player);
    }

    private void reopen(Player player) {
        new RegionCategoryMenu(engine, house, region, category, back).display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
