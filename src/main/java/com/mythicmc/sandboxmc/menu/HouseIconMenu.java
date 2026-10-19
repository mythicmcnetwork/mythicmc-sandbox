package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.support.BlockFmt;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.house.HouseSettings;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.util.Materials;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.UUID;

/**
 * Addressed by owner and slot, not a loaded {@link House}: the icon is part of the listing, and {@link
 * SandboxManageMenu} edits all five slots without loading them.
 */
public final class HouseIconMenu extends ChestMenu {

    private final UUID owner;
    private final int slot;
    private final String query;
    private final MenuList<Material> list;

    public HouseIconMenu(UUID owner, int slot, int page, String query) {
        super(Strings.text("menu.house-icon-menu.title"), ChestSize.SIX);
        this.owner = owner;
        this.slot = slot;
        this.query = query;
        this.list = new MenuList<Material>(this, ChestLayouts.INSIDE,
                material -> new HouseTileButton(materialTile(material), p -> choose(p, material)))
                .withSearch(Materials::prettyName);
        setTitleFunction(player -> list.titleWithPages(MiniText.mm(Strings.text("menu.house-icon-menu.title"))));
    }

    public void open(Player player) {
        if (!player.getUuid().equals(owner)) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text("menu.house-icon-menu.no-access"));
            return;
        }
        display(player);
    }

    @Override
    protected void registerButtons() {
        list.distribute(new ArrayList<>(Materials.matching(query)), this::reg);

        reg(size.bottomCenter() - 1, new HouseTileButton(
                MenuStack.of(Material.ARROW,
                        MiniText.mm(Strings.text("menu.house-icon-menu.back")), new Lore()),
                this::back));
        reg(size.bottomCenter(), new HouseTileButton(MenuBar.close(), Player::closeInventory));
    }

    private HouseSettings settings() {
        HouseManager houses = SandboxServices.houses();
        return houses == null ? null : houses.settingsOf(owner, slot);
    }

    private void back(Player player) {
        new SandboxManageMenu(owner, slot).open(player);
    }

    private ItemStack materialTile(Material material) {
        HouseSettings settings = settings();
        boolean current = settings != null && material.equals(settings.icon());
        // Same tile as the creative block picker (SelectBlockProxy), so two pickers over one list read the same.
        Component name = MiniText.mm("<title>" + BlockFmt.getName(material));
        Lore lore = new Lore();
        lore.add(MiniText.mm(Strings.text("menu.house-icon-menu.tile.id", "id", material.key().value())));
        lore.addEmpty();
        if (current) {
            lore.add(Strings.text("menu.house-icon-menu.tile.selected"));
            return MenuStack.of(material).hideFlags().glowing().name(name).lore(lore).build();
        }
        lore.add(Strings.text("menu.house-icon-menu.tile.click-to-set"));
        return MenuStack.of(material, name, lore);
    }

    private void choose(Player player, Material material) {
        HouseSettings settings = settings();
        if (settings == null) {
            back(player); // deleted from under us; the manage menu says so
            return;
        }
        settings.setIcon(material);
        settings.save();
        // BlockFmt, not Materials.prettyName: the tiles on this page use BlockFmt, so the names must match.
        String name = BlockFmt.getName(material);
        AuditLog.record(owner, slot, player.getUuid(), player.getUsername(), AuditAction.SETTING_ICON,
                name, null, player.getPosition(), material, false);
        SandboxServices.houses().invalidateBrowseCache();
        Sounds.success(player);
        Msg.changed(player, Msg.SUCCESS, SandboxManageMenu.FEEDBACK_SUBJECT, "menu.sandbox-manage-menu.feedback.icon",
                "slot", slot, "icon", MiniText.escape(name));
        back(player);
    }

    @Override
    protected MenuGate gate() {
        // Same gate as the manage menu: an icon is part of the listing, so it must not depend on which plot you stand
        // in.
        return SandboxManageMenu.OWN_SANDBOXES;
    }
}
