package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.item.MaterialCatalog;
import com.mythicmc.sandboxmc.npc.Npc;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.EquipmentSlot;
import net.minestom.server.entity.Player;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.List;

/**
 * One row of six tiles; each tile is the slot rather than a real storage slot, so every gesture is implemented here.
 * Left click puts a copy of the cursor item on the NPC (an outfit is a setting, the player keeps their item), right click empties it,
 * and a drag across tiles sets all of them via onButtonDrag, since a drag onto a button fires no click.
 * Known limit: a restart keeps the material only ({@code EntitySnapshot.NpcData.equipment}), so enchanted or renamed items come back plain.
 */
public final class NpcEquipmentMenu extends ChestMenu {

    /** {@code placeholder} stands in for an empty slot. */
    private record Gear(EquipmentSlot slot, String labelKey, Material placeholder) {
        String label() {
            return Strings.text("menu.npc-equipment-menu.label." + labelKey);
        }
    }

    private static final List<Gear> GEAR = List.of(
            new Gear(EquipmentSlot.HELMET, "head", Material.LEATHER_HELMET),
            new Gear(EquipmentSlot.CHESTPLATE, "chest", Material.LEATHER_CHESTPLATE),
            new Gear(EquipmentSlot.LEGGINGS, "legs", Material.LEATHER_LEGGINGS),
            new Gear(EquipmentSlot.BOOTS, "feet", Material.LEATHER_BOOTS),
            new Gear(EquipmentSlot.MAIN_HAND, "main-hand", Material.WOODEN_SWORD),
            new Gear(EquipmentSlot.OFF_HAND, "off-hand", Material.SHIELD));

    private static final int FIRST_SLOT = 11;

    private final Npc npc;

    public NpcEquipmentMenu(Npc npc) {
        super(Strings.text("menu.npc-equipment-menu.title"), ChestSize.FOUR);
        this.npc = npc;
    }

    public void open(Player player) {
        display(player);
    }

    @Override
    protected void registerButtons() {
        for (int i = 0; i < GEAR.size(); i++) {
            Gear gear = GEAR.get(i);
            int slot = FIRST_SLOT + i;
            reg(slot, new TileButton(p -> tile(gear), (p, click) -> {
                if (click.isRightClick()) {
                    takeOff(p, gear, slot);
                } else {
                    putOn(p, gear, slot);
                }
            }));
        }
        reg(size.bottomCenter() - 1, new TileButton(MenuBar.back(Strings.text("menu.npc-equipment-menu.back.destination")),
                player -> new NpcEditMenu(npc).open(player)));
        reg(size.bottomCenter(), new TileButton(MenuBar.close(), Player::closeInventory));
    }

    private ItemStack tile(Gear gear) {
        ItemStack worn = npc.getEquipment(gear.slot());
        boolean empty = worn == null || worn.isAir();
        var lore = MenuBar.lines(
                Strings.text("menu.npc-equipment-menu.slot.worn-on", "slot", gear.label().toLowerCase()), "",
                empty ? Strings.text("menu.npc-equipment-menu.slot.empty")
                        : Strings.text("menu.npc-equipment-menu.slot.wearing", "material", MaterialCatalog.prettyName(worn.material())),
                "", Strings.text("menu.npc-equipment-menu.slot.put-cta"));
        if (!empty) {
            lore.add(Strings.text("menu.npc-equipment-menu.slot.take-off-cta"));
        }
        // The worn item itself, so an enchanted helmet looks enchanted; a leather stand-in when empty.
        return MenuStack.extraLore(empty ? ItemStack.of(gear.placeholder()) : worn, lore)
                .name(MiniText.mm("<title>" + gear.label()))
                .hideFlags()
                .build();
    }

    @Override
    protected void onButtonDrag(InventoryPreClickEvent event, List<Integer> slots) {
        Player player = event.getPlayer();
        ItemStack held = player.getInventory().getCursorItem();
        if (held == null || held.isAir()) {
            return;
        }
        List<Integer> dressed = slots.stream().filter(s -> s >= FIRST_SLOT && s < FIRST_SLOT + GEAR.size()).toList();
        for (int slot : dressed) {
            npc.setEquipment(GEAR.get(slot - FIRST_SLOT).slot(), held.withAmount(1));
            ChestMenuInv.rerenderButton(slot, player);
        }
        if (dressed.size() == 1) {
            Sounds.success(player);
            announceWorn(player, held, GEAR.get(dressed.getFirst() - FIRST_SLOT));
        } else if (dressed.size() > 1) {
            Sounds.success(player);
            Msg.changed(player, Msg.SUCCESS, "menu.npc-equipment-menu.feedback.subject",
                    "menu.npc-equipment-menu.feedback.dragged", "item", MaterialCatalog.prettyName(held.material()),
                    "count", dressed.size());
        }
    }

    /**
     * ChestMenu cancels every click in the player's inventory, but an item has to reach the cursor first. Only left, right and drag
     * are allowed; shift-click and double-click would pull at tiles that are not items.
     */
    @Override
    public void handleClickPlayerInventoryWhileOpen(InventoryPreClickEvent event) {
        Click click = event.getClick();
        if (!(click instanceof Click.Left || click instanceof Click.Right || click instanceof Click.Drag)) {
            event.setCancelled(true);
        }
    }

    private void putOn(Player player, Gear gear, int slot) {
        ItemStack held = player.getInventory().getCursorItem();
        if (held == null || held.isAir()) {
            Sounds.fail(player);
            player.sendActionBar(MiniText.mm(Strings.text("menu.npc-equipment-menu.pickup-first")));
            return;
        }
        // One copy: the player keeps what they were holding.
        npc.setEquipment(gear.slot(), held.withAmount(1));
        Sounds.success(player);
        announceWorn(player, held, gear);
        ChestMenuInv.rerenderButton(slot, player);
    }

    private void takeOff(Player player, Gear gear, int slot) {
        ItemStack worn = npc.getEquipment(gear.slot());
        if (worn == null || worn.isAir()) {
            Sounds.fail(player);
            return;
        }
        npc.setEquipment(gear.slot(), ItemStack.AIR);
        Sounds.click(player);
        Msg.changed(player, Msg.WARN, "menu.npc-equipment-menu.feedback.subject",
                "menu.npc-equipment-menu.feedback.removed", "slot", gear.label().toLowerCase());
        ChestMenuInv.rerenderButton(slot, player);
    }

    private static void announceWorn(Player player, ItemStack item, Gear gear) {
        Msg.changed(player, Msg.SUCCESS, "menu.npc-equipment-menu.feedback.subject",
                "menu.npc-equipment-menu.feedback.worn", "item", MaterialCatalog.prettyName(item.material()),
                "slot", gear.label().toLowerCase());
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.NPCS);
    }
}
