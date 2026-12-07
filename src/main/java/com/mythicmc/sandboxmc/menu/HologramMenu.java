package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.Cta;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.hologram.Hologram;
import com.mythicmc.sandboxmc.hologram.HologramEntity;
import com.mythicmc.sandboxmc.npc.EntityPickup;
import com.mythicmc.sandboxmc.npc.Npc;
import com.mythicmc.sandboxmc.npc.SpawnableEntities;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.List;
import java.util.Locale;

public final class HologramMenu extends ChestMenu {

    private final HologramEntity holo;

    public HologramMenu(HologramEntity holo) {
        super(Strings.text("menu.hologram-menu.title"), ChestSize.FIVE);
        this.holo = holo;
    }

    public void open(Player player) {
        display(player);
    }

    private void reopen(Player player) {
        new HologramMenu(holo).open(player);
    }

    @Override
    protected void registerButtons() {
        String title = Strings.text("menu.hologram-menu.title");
        Hologram hologram = holo.hologram();
        String billboard = hologram.billboard().name();
        Pos pos = holo.getPosition();
        ChestLayouts.INSIDE.distribute(List.of(
                TileButton.any(MenuBar.tile(Material.NAME_TAG, Strings.text("menu.hologram-menu.edit-lines.title"),
                        MenuBar.block("menu.hologram-menu.edit-lines.desc", "",
                                Strings.text("menu.hologram-menu.edit-lines.lines-count", "count", hologram.size()), "",
                                Strings.text("menu.hologram-menu.click-to-open"))),
                        p -> new HologramEditMenu(hologram, title, this::reopen).open(p)),
                TileButton.any(MenuBar.tile(Material.ITEM_FRAME, Strings.text("menu.hologram-menu.appearance.title"),
                        MenuBar.block("menu.hologram-menu.appearance.desc", "",
                                Strings.text("menu.hologram-menu.appearance.panel",
                                        "percent", hologram.backgroundOpacity() * 100 / 255),
                                Strings.text("menu.hologram-menu.appearance.billboard", "value",
                                        billboard.charAt(0) + billboard.substring(1).toLowerCase(Locale.ROOT)), "",
                                Strings.text("menu.hologram-menu.click-to-open"))),
                        p -> new HologramStyleMenu(hologram, Capability.DECOR, title, this::reopen).open(p)),
                new TileButton(MenuBar.tile(Material.COMPASS, Strings.text("menu.hologram-menu.location.title"),
                        MenuBar.lines(Strings.text("menu.hologram-menu.location.desc"), "",
                                Strings.text("menu.hologram-menu.location.x", "value", round(pos.x())),
                                Strings.text("menu.hologram-menu.location.y", "value", round(pos.y())),
                                Strings.text("menu.hologram-menu.location.z", "value", round(pos.z())), "",
                                Cta.right(Strings.text("menu.hologram-menu.location.edit-coords")),
                                Cta.left(Strings.text("menu.hologram-menu.location.teleport-here")))),
                        player -> {
                            Sounds.success(player);
                            player.closeInventory();
                            player.teleport(holo.getPosition());
                        },
                        player -> new LocationMenu(Strings.text("menu.hologram-menu.location.subject"), holo,
                                this::moveTo, Capability.DECOR, title, this::reopen).open(player)),
                new TileButton(linkTile(), p -> new LinkNpcMenu(holo).open(p), this::unlinkOrLink),
                TileButton.any(MenuBar.tile(Material.BUNDLE, Strings.text("menu.hologram-menu.pickup.title"),
                        MenuBar.block("menu.hologram-menu.pickup.tile-desc", "",
                                Strings.text("menu.hologram-menu.pickup.click"))), this::pickUp)), this::reg);

        // Remove sits past Close deliberately, so the destructive action is not next to the exit button.
        reg(size.bottomCenter() - 1, TileButton.any(MenuBar.back(Strings.text("menu.hologram-menu.back")),
                HologramListMenu::openFor));
        reg(size.bottomCenter(), TileButton.any(MenuBar.close(), Player::closeInventory));
        reg(size.bottomCenter() + 1, TileButton.any(MenuBar.tile(Material.TNT, Strings.text("menu.hologram-menu.remove.title"),
                MenuBar.lines(Strings.text("menu.hologram-menu.remove.desc"), "",
                        Strings.text("menu.hologram-menu.remove.click"))), this::confirmRemove));
    }

    private ItemStack linkTile() {
        Lore lore = MenuBar.wrapped(Strings.text("menu.hologram-menu.link.desc"), "");
        if (holo.isLinked()) {
            Npc npc = holo.linkedNpc();
            // Linked but unresolved is normal for a tick after plot load, and permanent if its NPC is gone.
            lore.add(Strings.text("menu.hologram-menu.link.linked-to", "value", npc != null
                            ? SpawnableEntities.prettyName(npc.getEntityType())
                            : Strings.text("menu.hologram-menu.link.unresolved-npc")))
                    .addEmpty()
                    .add(Cta.left(Strings.text("menu.hologram-menu.link.different-npc")))
                    .add(Cta.right(Strings.text("menu.hologram-menu.link.unlink")));
        } else {
            lore.add(Strings.text("menu.hologram-menu.link.none"))
                    .addEmpty()
                    .add(Cta.left(Strings.text("menu.hologram-menu.link.pick-npc")))
                    .add(MenuBar.block("menu.hologram-menu.link.pickup-hint"));
        }
        return MenuBar.tile(Material.LEAD, Strings.text("menu.hologram-menu.link.title"), lore);
    }

    private void unlinkOrLink(Player player) {
        if (!holo.isLinked()) {
            new LinkNpcMenu(holo).open(player);
            return;
        }
        holo.unlink();
        Sounds.success(player);
        Msg.banner(player, Msg.SUCCESS, Strings.text("menu.hologram-menu.unlinked.banner-subject"),
                Strings.text("menu.hologram-menu.unlinked.banner-text"));
        reopen(player);
    }

    /**
     * The marker armor stand carries the position but the lines are anchored separately, so a bare teleport leaves the
     * text behind. Re-place off the teleport's future: teleport is async, so placeHologram would read the old position.
     */
    private void moveTo(Pos target) {
        holo.teleport(target).thenRun(holo::placeHologram);
    }

    private void pickUp(Player player) {
        ItemStack item = EntityPickup.of(holo, Material.NAME_TAG, Strings.text("menu.hologram-menu.pickup.name"),
                Strings.lines("menu.hologram-menu.pickup.description").toArray(String[]::new));
        AuditLog.record(player, AuditAction.HOLOGRAM_DELETED, firstLine(), "Picked up");
        holo.remove();
        player.getInventory().addItemStack(item);
        player.closeInventory();
        Sounds.success(player);
        Msg.banner(player, Msg.SUCCESS, Strings.text("menu.hologram-menu.pickup.banner-subject"),
                Strings.text("menu.hologram-menu.pickup.banner-text"));
    }

    private void confirmRemove(Player player) {
        ItemStack question = new ItemBuilder(Material.NAME_TAG)
                .name(Style.DESTRUCTIVE + Strings.text("menu.hologram-menu.confirm.title"))
                .lore(Strings.lines("menu.hologram-menu.confirm.desc"))
                .build();
        new ConfirmMenu(Strings.text("menu.hologram-menu.confirm.prompt"), question, confirmer -> {
            AuditLog.record(confirmer, AuditAction.HOLOGRAM_DELETED, firstLine(), "Deleted for good");
            holo.remove();
            confirmer.closeInventory();
            Sounds.success(confirmer);
            Msg.changed(confirmer, Msg.WARN, "menu.hologram-menu.feedback.subject", "menu.hologram-menu.feedback.removed");
        }, this::reopen).open(player);
    }

    private String firstLine() {
        List<String> lines = holo.hologram().lines();
        return lines.isEmpty() ? "Hologram" : lines.getFirst();
    }

    private static String round(double value) {
        return String.format("%.1f", value);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.DECOR);
    }
}
