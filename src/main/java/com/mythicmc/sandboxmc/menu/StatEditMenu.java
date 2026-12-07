package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.StatService;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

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
        reg(13, TileButton.any(() -> MenuBar.tile(StatFormat.icon(key), "<#c43fd1>" + key, MenuBar.lines("",
                Strings.text("menu.stat-edit-menu.info.total", "value", current(true)),
                Strings.text("menu.stat-edit-menu.info.mine", "value", current(false)))), p -> {
        }));
        reg(20, TileButton.any(MenuBar.tile(Material.SUNFLOWER, Strings.text("menu.stat-edit-menu.set-global.title"),
                MenuBar.lines(Strings.text("menu.stat-edit-menu.set-global.lore", "key", key), "",
                        Strings.text("menu.stat-edit-menu.click-set"))), p -> promptSet(p, true)));
        reg(21, TileButton.any(MenuBar.tile(Material.NAME_TAG, Strings.text("menu.stat-edit-menu.set-mine.title"),
                MenuBar.lines(Strings.text("menu.stat-edit-menu.set-mine.lore", "key", key), "",
                        Strings.text("menu.stat-edit-menu.click-set"))), p -> promptSet(p, false)));
        reg(23, TileButton.any(MenuBar.tile(Material.WATER_BUCKET, Strings.text("menu.stat-edit-menu.reset.title"),
                MenuBar.wrapped(Strings.text("menu.stat-edit-menu.reset.lore"), "",
                        Strings.text("menu.stat-edit-menu.reset.click"))), this::confirmReset));
        reg(24, TileButton.any(MenuBar.tile(Material.TNT, Strings.text("menu.stat-edit-menu.delete.title"),
                MenuBar.wrapped(Strings.text("menu.stat-edit-menu.delete.lore", "key", key), "",
                        Strings.text("menu.stat-edit-menu.delete.click"))), this::confirmDelete));

        reg(size.bottomCenter() - 1, TileButton.any(MenuBar.arrow(Strings.text("menu.stat-edit-menu.back")), this::backToManage));
        reg(size.bottomCenter(), TileButton.any(MenuBar.close(), Player::closeInventory));
    }

    /** The sandbox-wide value, or the owner's own. */
    private String current(boolean global) {
        StatService stats = SandboxServices.stats();
        return StatFormat.format(global ? stats.getGlobal(house, key, 0) : stats.get(house.owner(), house, key, 0));
    }

    private void backToManage(Player player) {
        new StatsEditor(house, new StatsEditor.Mode.Manage()).display(player);
    }

    private void promptSet(Player player, boolean global) {
        String label = Strings.text(global ? "menu.stat-edit-menu.label.global" : "menu.stat-edit-menu.label.mine");
        SignUX.display(player, new String[]{current(global), SignUX.UNDERLINE, label, ""}, inputs -> {
            try {
                double value = Double.parseDouble(inputs[0] == null ? "" : inputs[0].trim());
                if (global) {
                    SandboxServices.stats().setGlobal(house, key, value);
                } else {
                    SandboxServices.stats().set(player.getUuid(), house, key, value);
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
        new ConfirmMenu(Strings.text("menu.stat-edit-menu.reset-confirm.dialog-title"), question, p -> {
            SandboxServices.stats().setGlobal(house, key, 0);
            SandboxServices.stats().set(p.getUuid(), house, key, 0);
            Sounds.success(p);
            Msg.changed(p, Msg.WARN, "menu.stat-edit-menu.feedback.subject",
                    "menu.stat-edit-menu.feedback.reset", "key", MiniText.escape(key));
            reopen(p);
        }, this::reopen).open(player);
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
            backToManage(p);
        }, this::reopen).open(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
