package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.Cta;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.hologram.Hologram;
import com.mythicmc.sandboxmc.hologram.HologramEntity;
import com.mythicmc.sandboxmc.npc.EntityPickup;
import com.mythicmc.sandboxmc.npc.Npc;
import com.mythicmc.sandboxmc.npc.SpawnableEntities;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.List;

public final class HologramMenu extends ChestMenu {

    private final HologramEntity holo;

    public HologramMenu(HologramEntity holo) {
        super(Strings.text("menu.hologram-menu.title"), ChestSize.FIVE);
        this.holo = holo;
    }

    public void open(Player player) {
        display(player);
    }

    @Override
    protected void registerButtons() {
        List<ChestButton> tiles = List.of(
                new DecorTileButton(editLinesTile(), player ->
                        new HologramEditMenu(holo.hologram(), Strings.text("menu.hologram-menu.title"),
                                p -> new HologramMenu(holo).open(p)).open(player)),

                new DecorTileButton(appearanceTile(), player ->
                        new HologramStyleMenu(holo.hologram(), Capability.DECOR, Strings.text("menu.hologram-menu.title"),
                                p -> new HologramMenu(holo).open(p)).open(player)),

                new DecorTileButton(locationTile(),
                        player -> {
                            Sounds.success(player);
                            player.closeInventory();
                            player.teleport(holo.getPosition());
                        },
                        player -> new LocationMenu(Strings.text("menu.hologram-menu.location.subject"), holo, this::moveTo, Capability.DECOR,
                                Strings.text("menu.hologram-menu.title"), p -> new HologramMenu(holo).open(p)).open(player)),

                new DecorTileButton(linkTile(), this::openLinkPicker, this::unlinkOrLink),

                new DecorTileButton(pickUpTile(), this::pickUp));
        ChestLayouts.INSIDE.distribute(tiles, this::reg);

        // Remove sits past Close deliberately, so the destructive action is not next to the exit button.
        reg(size.bottomCenter() - 1, new DecorTileButton(
                MenuBar.back(Strings.text("menu.hologram-menu.back")),
                HologramListMenu::openFor));

        reg(size.bottomCenter(), new DecorTileButton(
                MenuBar.close(),
                Player::closeInventory));

        reg(size.bottomCenter() + 1, new DecorTileButton(removeTile(), this::confirmRemove));
    }

    private ItemStack appearanceTile() {
        Hologram hologram = holo.hologram();
        List<String> desc = Strings.lines("menu.hologram-menu.appearance.desc");
        Lore lore = new Lore()
                .add(desc.get(0))
                .add(desc.get(1))
                .add(desc.get(2))
                .addEmpty()
                .add(Strings.text("menu.hologram-menu.appearance.panel",
                        "percent", hologram.backgroundOpacity() * 100 / 255))
                .add(Strings.text("menu.hologram-menu.appearance.billboard",
                        "value", hologram.billboard().name().charAt(0)
                                + hologram.billboard().name().substring(1).toLowerCase(java.util.Locale.ROOT)))
                .addEmpty()
                .add(Strings.text("menu.hologram-menu.click-to-open"));
        return MenuStack.of(Material.ITEM_FRAME, MiniText.mm(Strings.text("menu.hologram-menu.appearance.title")), lore);
    }

    private ItemStack linkTile() {
        Npc npc = holo.linkedNpc();
        Lore lore = new Lore();
        lore.wrap(Strings.text("menu.hologram-menu.link.desc"));
        lore.addEmpty();
        if (holo.isLinked()) {
            // Linked but unresolved is normal for a tick after plot load, and permanent if its NPC is gone.
            lore.add(Strings.text("menu.hologram-menu.link.linked-to", "value", npc != null
                    ? SpawnableEntities.prettyName(npc.getEntityType())
                    : Strings.text("menu.hologram-menu.link.unresolved-npc")));
            lore.addEmpty();
            lore.add(Cta.left(Strings.text("menu.hologram-menu.link.different-npc")));
            lore.add(Cta.right(Strings.text("menu.hologram-menu.link.unlink")));
        } else {
            lore.add(Strings.text("menu.hologram-menu.link.none"));
            lore.addEmpty();
            lore.add(Cta.left(Strings.text("menu.hologram-menu.link.pick-npc")));
            List<String> pickupHint = Strings.lines("menu.hologram-menu.link.pickup-hint");
            lore.add(pickupHint.get(0));
            lore.add(pickupHint.get(1));
        }
        return MenuStack.of(Material.LEAD, MiniText.mm(Strings.text("menu.hologram-menu.link.title")), lore);
    }

    private void openLinkPicker(Player player) {
        new LinkNpcMenu(holo).open(player);
    }

    private void unlinkOrLink(Player player) {
        if (!holo.isLinked()) {
            openLinkPicker(player);
            return;
        }
        holo.unlink();
        Sounds.success(player);
        Msg.banner(player, Msg.SUCCESS, Strings.text("menu.hologram-menu.unlinked.banner-subject"),
                Strings.text("menu.hologram-menu.unlinked.banner-text"));
        new HologramMenu(holo).open(player);
    }

    private ItemStack editLinesTile() {
        List<String> desc = Strings.lines("menu.hologram-menu.edit-lines.desc");
        Lore lore = new Lore()
                .add(desc.get(0))
                .add(desc.get(1))
                .addEmpty()
                .add(Strings.text("menu.hologram-menu.edit-lines.lines-count", "count", holo.hologram().size()))
                .addEmpty()
                .add(Strings.text("menu.hologram-menu.click-to-open"));
        return MenuStack.of(Material.NAME_TAG, MiniText.mm(Strings.text("menu.hologram-menu.edit-lines.title")), lore);
    }

    private ItemStack locationTile() {
        Pos pos = holo.getPosition();
        Lore lore = new Lore()
                .add(Strings.text("menu.hologram-menu.location.desc"))
                .addEmpty()
                .add(Strings.text("menu.hologram-menu.location.x", "value", round(pos.x())))
                .add(Strings.text("menu.hologram-menu.location.y", "value", round(pos.y())))
                .add(Strings.text("menu.hologram-menu.location.z", "value", round(pos.z())))
                .addEmpty()
                .add(Cta.right(Strings.text("menu.hologram-menu.location.edit-coords")))
                .add(Cta.left(Strings.text("menu.hologram-menu.location.teleport-here")));
        return MenuStack.of(Material.COMPASS, MiniText.mm(Strings.text("menu.hologram-menu.location.title")), lore);
    }

    /**
     * The marker armor stand carries the position but the lines are anchored separately, so a bare teleport leaves the
     * text behind.
     */
    private void moveTo(Pos target) {
        // Re-place off the teleport's future: teleport is async, so placeHologram would read the old position.
        holo.teleport(target).thenRun(holo::placeHologram);
    }

    private ItemStack pickUpTile() {
        List<String> desc = Strings.lines("menu.hologram-menu.pickup.tile-desc");
        Lore lore = new Lore()
                .add(desc.get(0))
                .add(desc.get(1))
                .addEmpty()
                .add(Strings.text("menu.hologram-menu.pickup.click"));
        return MenuStack.of(Material.BUNDLE, MiniText.mm(Strings.text("menu.hologram-menu.pickup.title")), lore);
    }

    private ItemStack removeTile() {
        Lore lore = new Lore()
                .add(Strings.text("menu.hologram-menu.remove.desc"))
                .addEmpty()
                .add(Strings.text("menu.hologram-menu.remove.click"));
        return MenuStack.of(Material.TNT, MiniText.mm(Strings.text("menu.hologram-menu.remove.title")), lore);
    }

    private void pickUp(Player player) {
        List<String> desc = Strings.lines("menu.hologram-menu.pickup.description");
        ItemStack item = EntityPickup.of(holo, Material.fromKey("minecraft:name_tag"),
                Strings.text("menu.hologram-menu.pickup.name"),
                desc.get(0), desc.get(1), desc.get(2));
        AuditLog.record(player, AuditAction.HOLOGRAM_DELETED, firstLine(), "Picked up");
        holo.remove();
        player.getInventory().addItemStack(item);
        player.closeInventory();
        Sounds.success(player);
        Msg.banner(player, Msg.SUCCESS, Strings.text("menu.hologram-menu.pickup.banner-subject"),
                Strings.text("menu.hologram-menu.pickup.banner-text"));
    }

    private void confirmRemove(Player player) {
        List<String> confirmDesc = Strings.lines("menu.hologram-menu.confirm.desc");
        ItemStack question = new ItemBuilder(Material.fromKey("minecraft:name_tag"))
                .name(Style.DESTRUCTIVE + Strings.text("menu.hologram-menu.confirm.title"))
                .lore(confirmDesc.get(0), confirmDesc.get(1))
                .build();
        new ConfirmMenu(Strings.text("menu.hologram-menu.confirm.prompt"), question,
                confirmer -> {
                    AuditLog.record(confirmer, AuditAction.HOLOGRAM_DELETED, firstLine(), "Deleted for good");
                    holo.remove();
                    confirmer.closeInventory();
                    Sounds.success(confirmer);
                    Msg.changed(confirmer, Msg.WARN, "menu.hologram-menu.feedback.subject",
                            "menu.hologram-menu.feedback.removed");
                },
                player2 -> new HologramMenu(holo).open(player2)).open(player);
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
