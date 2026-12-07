package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

/**
 * The sandbox's own settings, one tile each. Game rules, the listing (name, icon, category, publishing) and visitor
 * tools are separate menus, not settings.
 */
public final class HouseSettingsEditor extends ChestMenu {

    private static HouseManager houses;

    private final House house;

    private HouseSettingsEditor(House house) {
        super(Strings.text("menu.house-settings-menu.title"), ChestSize.SIX);
        this.house = house;
    }

    public static void init(HouseManager houses) {
        HouseSettingsEditor.houses = houses;
    }

    public static void open(Player player) {
        House house = houses.byInstance(player.getInstance());
        if (house == null) {
            Msg.cant(player, Strings.text("menu.house-settings-editor.not-standing-in-sandbox"));
        } else if (!SandboxServices.canManage(player, house)) {
            Msg.cant(player, Strings.text("menu.house-settings-editor.not-owner"));
        } else {
            new HouseSettingsEditor(house).display(player);
        }
    }

    @Override
    protected void registerButtons() {
        reg(10, TileButton.any(this::alwaysSpawnTile, this::toggleAlwaysSpawn));
        reg(size.bottomCenter() - 1, TileButton.any(MenuBar.arrow(Strings.text("menu.house-settings-menu.back")),
                p -> new HouseManageMenu().open(p)));
        reg(size.bottomCenter(), TileButton.any(MenuBar.close(), Player::closeInventory));
    }

    private ItemStack alwaysSpawnTile() {
        boolean on = house.settings().alwaysSpawnAtSpawn();
        return MenuBar.tile(Material.RESPAWN_ANCHOR, Strings.text("menu.house-settings-menu.always-spawn.name"),
                MenuBar.wrapped(Strings.text("menu.house-settings-menu.always-spawn.description"), "",
                        Strings.text(on ? "menu.house-settings-menu.state-on" : "menu.house-settings-menu.state-off"), "",
                        Strings.text("menu.house-settings-menu.click-to-toggle")), on);
    }

    private void toggleAlwaysSpawn(Player player) {
        if (!SandboxServices.canManage(player, house)) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text("menu.house-settings-editor.not-owner"));
            return;
        }
        boolean on = !house.settings().alwaysSpawnAtSpawn();
        house.settings().setAlwaysSpawnAtSpawn(on);
        if (!house.settings().save()) {
            house.settings().setAlwaysSpawnAtSpawn(!on);
            Sounds.fail(player);
            Msg.cant(player, Strings.text("menu.house-settings-menu.save-failed"));
            return;
        }
        String name = Strings.text("menu.house-settings-menu.always-spawn.plain");
        AuditLog.record(house, player, AuditAction.SETTING_SPAWN, name, on ? "on" : "off");
        Sounds.success(player);
        Msg.changed(player, on ? Msg.SUCCESS : Msg.WARN, "menu.house-settings-menu.feedback.subject",
                on ? "menu.house-settings-menu.feedback.on" : "menu.house-settings-menu.feedback.off", "setting", name);
        reload().display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.OPEN_MENU);
    }
}
