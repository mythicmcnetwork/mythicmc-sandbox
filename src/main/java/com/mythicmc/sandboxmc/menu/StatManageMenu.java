package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.StatService;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class StatManageMenu extends ChestMenu {

    // Allowed key characters mirror the placeholder pattern %stat_<key>% so a created key resolves.
    private static final String KEY_CHARS = "[a-zA-Z0-9_]+";

    private final House house;
    private final MenuList<String> list;

    public StatManageMenu(House house, int page) {
        super(Strings.text("menu.stat-manage-menu.title"));
        this.house = house;
        this.list = new MenuList<>(this, ChestLayouts.INSIDE,
                key -> new StatTileButton(() -> renderStat(key), (p, c) -> new StatEditMenu(house, key).open(p)));
    }

    public void open(Player player) {
        display(player);
    }

    private static List<String> sortedKeys(House house) {
        List<String> keys = new ArrayList<>(SandboxServices.stats().keys(house));
        keys.sort(String.CASE_INSENSITIVE_ORDER);
        return keys;
    }

    private void reopen(Player player) {
        reload().display(player);
    }

    @Override
    protected void registerButtons() {
        list.distribute(sortedKeys(house), this::reg);

        reg(size.minus(2), new StatTileButton(this::renderCreate, (p, c) -> promptCreate(p)));

        reg(size.bottomCenter() - 1, new StatTileButton(this::renderBack, (p, c) -> {
            new StatsMenu(house, house.owner(), 0).open(p);
        }));
        reg(size.bottomCenter(), new StatTileButton(MenuBar::close, (p, c) -> p.closeInventory()));
    }

    private ItemStack renderStat(String key) {
        StatService stats = SandboxServices.stats();
        Component name = MiniText.mm("<#c43fd1>" + key);
        Lore lore = new Lore();
        lore.addEmpty();
        lore.add(Strings.text("menu.stat-manage-menu.stat.total", "value", StatFormat.format(stats.getGlobal(house, key, 0))));
        lore.addEmpty();
        lore.add(Strings.text("menu.stat-manage-menu.stat.click"));
        return MenuStack.of(StatFormat.icon(key), name, lore);
    }

    private ItemStack renderCreate() {
        Component name = MiniText.mm(Strings.text("menu.stat-manage-menu.create.title"));
        Lore lore = new Lore();
        lore.wrap(Strings.text("menu.stat-manage-menu.create.lore"));
        lore.addEmpty();
        lore.add(Strings.text("menu.stat-manage-menu.create.click"));
        return MenuStack.of(Material.NETHER_STAR, name, lore);
    }

    private ItemStack renderBack() {
        Component name = MiniText.mm(Strings.text("menu.stat-manage-menu.back"));
        return MenuStack.of(Material.ARROW, name, new Lore());
    }

    private void promptCreate(Player player) {
        SignUX.display(player, SignUX.inputLines(Strings.text("menu.stat-manage-menu.prompt.key-label")), inputs -> {
            String raw = inputs[0] == null ? "" : inputs[0];
            String key = raw.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
            if (key.isBlank() || !key.matches(KEY_CHARS)) {
                Sounds.fail(player);
                reopen(player);
                return;
            }
            SignUX.display(player, new String[]{"0", SignUX.UNDERLINE, Strings.text("menu.stat-manage-menu.prompt.value-label"), ""}, valueInputs -> {
                try {
                    double value = Double.parseDouble(valueInputs[0] == null ? "0" : valueInputs[0].trim());
                    StatService stats = SandboxServices.stats();
                    stats.setGlobal(house, key, value); // also ensureRegisters the placeholder family
                    Sounds.success(player);
                    Msg.changed(player, Msg.SUCCESS, "menu.stat-manage-menu.feedback.subject",
                            "menu.stat-manage-menu.feedback.created",
                            "key", MiniText.escape(key), "value", StatFormat.format(value));
                    new StatEditMenu(house, key).open(player);
                } catch (NumberFormatException e) {
                    Sounds.fail(player);
                    reopen(player);
                }
            });
        });
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
