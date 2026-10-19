package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import net.minestom.server.item.ItemStack;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;

/**
 * The sandbox's own settings, one tile each, paged. Game rules, the listing (name, icon, category, publishing) and
 * visitor tools are separate menus, not settings.
 */
public final class HouseSettingsMenu extends ChestMenu {

    private final House house;
    private final MenuList<ChestButton> list = new MenuList<>(this, ChestLayouts.INSIDE, (ChestButton button) -> button);

    public HouseSettingsMenu(House house) {
        super(Strings.text("menu.house-settings-menu.title"), ChestSize.SIX);
        this.house = house;
        setTitleFunction(player -> list.titleWithPages(MiniText.mm(Strings.text("menu.house-settings-menu.title"))));
    }

    public void open(Player player) {
        display(player);
    }

    @Override
    protected void registerButtons() {
        list.distribute(settings(), this::reg);

        reg(size.bottomCenter() - 1, new HouseTileButton(
                MenuStack.of(Material.ARROW,
                        MiniText.mm(Strings.text("menu.house-settings-menu.back")), new Lore()),
                p -> new HouseManageMenu().open(p)));
        reg(size.bottomCenter(), new HouseTileButton(MenuBar.close(), Player::closeInventory));
    }

    private List<ChestButton> settings() {
        return List.of(new HouseTileButton(this::alwaysSpawnTile, this::toggleAlwaysSpawn));
    }

    private ItemStack alwaysSpawnTile() {
        boolean on = house.settings().alwaysSpawnAtSpawn();
        Lore lore = new Lore()
                .addWrapped(Strings.text("menu.house-settings-menu.always-spawn.description"))
                .addEmpty()
                .add(Strings.text(on ? "menu.house-settings-menu.state-on" : "menu.house-settings-menu.state-off"))
                .addEmpty()
                .add(Strings.text("menu.house-settings-menu.click-to-toggle"));
        ItemBuilder2 builder = MenuStack.of(Material.RESPAWN_ANCHOR).hideFlags()
                .name(MiniText.mm(Strings.text("menu.house-settings-menu.always-spawn.name"))).lore(lore);
        if (on) {
            builder.glowing();
        }
        return builder.build();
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
