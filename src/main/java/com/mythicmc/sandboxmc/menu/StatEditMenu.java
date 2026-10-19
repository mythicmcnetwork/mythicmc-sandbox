package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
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

import java.util.function.Consumer;

public final class StatEditMenu extends ChestMenu {

    private final House house;
    private final String key;

    public StatEditMenu(House house, String key) {
        super(Strings.text("menu.stat-edit-menu.title", "key", key), ChestSize.FOUR);
        this.house = house;
        this.key = key;
    }

    public void open(Player player) {
        display(player);
    }

    private void reopen(Player player) {
        new StatEditMenu(house, key).display(player);
    }

    @Override
    protected void registerButtons() {
        reg(13, new StatTileButton(this::renderInfo, (p, c) -> {
        }));

        reg(20, new StatTileButton(this::renderSetGlobal, (p, c) -> promptSet(p, true)));
        reg(21, new StatTileButton(this::renderSetMine, (p, c) -> promptSet(p, false)));
        reg(23, new StatTileButton(this::renderReset, (p, c) -> confirmReset(p)));
        reg(24, new StatTileButton(this::renderDelete, (p, c) -> confirmDelete(p)));

        reg(size.bottomCenter() - 1, new StatTileButton(this::renderBack, (p, c) -> {
            new StatManageMenu(house, 0).open(p);
        }));
        reg(size.bottomCenter(), new StatTileButton(this::renderClose, (p, c) -> p.closeInventory()));
    }

    private ItemStack renderInfo() {
        StatService stats = SandboxServices.stats();
        String global = StatFormat.format(stats.getGlobal(house, key, 0));
        String mine = StatFormat.format(stats.get(house.owner(), house, key, 0));
        Component name = MiniText.mm("<#c43fd1>" + key);
        Lore lore = new Lore();
        lore.addEmpty();
        lore.add(Strings.text("menu.stat-edit-menu.info.total", "value", global));
        lore.add(Strings.text("menu.stat-edit-menu.info.mine", "value", mine));
        return MenuStack.of(StatFormat.icon(key), name, lore);
    }

    private ItemStack renderSetGlobal() {
        Component name = MiniText.mm(Strings.text("menu.stat-edit-menu.set-global.title"));
        Lore lore = new Lore();
        lore.add(Strings.text("menu.stat-edit-menu.set-global.lore", "key", key));
        lore.addEmpty();
        lore.add(Strings.text("menu.stat-edit-menu.click-set"));
        return MenuStack.of(Material.SUNFLOWER, name, lore);
    }

    private ItemStack renderSetMine() {
        Component name = MiniText.mm(Strings.text("menu.stat-edit-menu.set-mine.title"));
        Lore lore = new Lore();
        lore.add(Strings.text("menu.stat-edit-menu.set-mine.lore", "key", key));
        lore.addEmpty();
        lore.add(Strings.text("menu.stat-edit-menu.click-set"));
        return MenuStack.of(Material.NAME_TAG, name, lore);
    }

    private ItemStack renderReset() {
        Component name = MiniText.mm(Strings.text("menu.stat-edit-menu.reset.title"));
        Lore lore = new Lore();
        lore.wrap(Strings.text("menu.stat-edit-menu.reset.lore"));
        lore.addEmpty();
        lore.add(Strings.text("menu.stat-edit-menu.reset.click"));
        return MenuStack.of(Material.WATER_BUCKET, name, lore);
    }

    private ItemStack renderDelete() {
        Component name = MiniText.mm(Strings.text("menu.stat-edit-menu.delete.title"));
        Lore lore = new Lore();
        lore.wrap(Strings.text("menu.stat-edit-menu.delete.lore", "key", key));
        lore.addEmpty();
        lore.add(Strings.text("menu.stat-edit-menu.delete.click"));
        return MenuStack.of(Material.TNT, name, lore);
    }

    private ItemStack renderBack() {
        Component name = MiniText.mm(Strings.text("menu.stat-edit-menu.back"));
        return MenuStack.of(Material.ARROW, name, new Lore());
    }

    private ItemStack renderClose() {
        Component name = MiniText.mm(Strings.text("menu.stat-edit-menu.close"));
        return MenuStack.of(Material.BARRIER, name, new Lore());
    }

    private void promptSet(Player player, boolean global) {
        StatService stats = SandboxServices.stats();
        String current = global ? StatFormat.format(stats.getGlobal(house, key, 0))
                : StatFormat.format(stats.get(house.owner(), house, key, 0));
        String label = global ? Strings.text("menu.stat-edit-menu.label.global") : Strings.text("menu.stat-edit-menu.label.mine");
        SignUX.display(player, new String[]{current, SignUX.UNDERLINE, label, ""}, inputs -> {
            try {
                double value = Double.parseDouble(inputs[0] == null ? "" : inputs[0].trim());
                if (global) {
                    stats.setGlobal(house, key, value);
                } else {
                    stats.set(player.getUuid(), house, key, value);
                }
                Sounds.success(player);
                Msg.changed(player, Msg.SUCCESS, "menu.stat-edit-menu.feedback.subject",
                        global ? "menu.stat-edit-menu.feedback.set-global" : "menu.stat-edit-menu.feedback.set-mine",
                        "key", MiniText.escape(key), "value", StatFormat.format(value));
            } catch (NumberFormatException e) {
                Sounds.fail(player);
            }
            reopen(player);
        });
    }

    private void confirmReset(Player player) {
        ItemStack question = new ItemBuilder(Material.WATER_BUCKET)
                .name("#F5A52A" + Strings.text("menu.stat-edit-menu.reset-confirm.title", "key", key))
                .lore(Strings.lines("menu.stat-edit-menu.reset-confirm.lore", "key", key))
                .build();
        Consumer<Player> reopen = this::reopen;
        new ConfirmMenu(Strings.text("menu.stat-edit-menu.reset-confirm.dialog-title"), question, p -> {
            StatService stats = SandboxServices.stats();
            stats.setGlobal(house, key, 0);
            stats.set(p.getUuid(), house, key, 0);
            Sounds.success(p);
            Msg.changed(p, Msg.WARN, "menu.stat-edit-menu.feedback.subject",
                    "menu.stat-edit-menu.feedback.reset", "key", MiniText.escape(key));
            reopen.accept(p);
        }, reopen).open(player);
    }

    private void confirmDelete(Player player) {
        ItemStack question = new ItemBuilder(Material.TNT)
                .name(Style.DESTRUCTIVE + Strings.text("menu.stat-edit-menu.delete-confirm.title", "key", key))
                .lore(Strings.lines("menu.stat-edit-menu.delete-confirm.lore", "key", key))
                .build();
        new ConfirmMenu(Strings.text("menu.stat-edit-menu.delete-confirm.dialog-title"), question, p -> {
            SandboxServices.stats().deleteKey(house, key);
            Sounds.success(p);
            Msg.changed(p, Msg.WARN, "menu.stat-edit-menu.feedback.subject",
                    "menu.stat-edit-menu.feedback.deleted", "key", MiniText.escape(key));
            new StatManageMenu(house, 0).open(p);
        }, this::reopen).open(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
