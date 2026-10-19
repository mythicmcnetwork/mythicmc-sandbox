package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.item.MaterialCatalog;
import com.mythicmc.sandboxmc.npc.Npc;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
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

    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HELMET, EquipmentSlot.CHESTPLATE, EquipmentSlot.LEGGINGS,
            EquipmentSlot.BOOTS, EquipmentSlot.MAIN_HAND, EquipmentSlot.OFF_HAND};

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
        for (int i = 0; i < SLOTS.length; i++) {
            reg(FIRST_SLOT + i, new SlotButton(SLOTS[i]));
        }

        reg(size.bottomCenter() - 1, new TileButton(MenuBar.back(Strings.text("menu.npc-equipment-menu.back.destination")),
                player -> new NpcEditMenu(npc).open(player)));
        reg(size.bottomCenter(), new TileButton(MenuBar.close(), Player::closeInventory));
    }

    @Override
    protected void onButtonDrag(InventoryPreClickEvent event, List<Integer> slots) {
        Player player = event.getPlayer();
        ItemStack held = player.getInventory().getCursorItem();
        if (held == null || held.isAir()) {
            return;
        }
        int dressed = 0;
        EquipmentSlot last = null;
        for (int slot : slots) {
            EquipmentSlot equipmentSlot = at(slot);
            if (equipmentSlot != null) {
                npc.setEquipment(equipmentSlot, held.withAmount(1));
                ChestMenuInv.rerenderButton(slot, player);
                dressed++;
                last = equipmentSlot;
            }
        }
        if (dressed > 0) {
            Sounds.success(player);
            if (dressed == 1) {
                announceWorn(player, held, last);
            } else {
                Msg.changed(player, Msg.SUCCESS, "menu.npc-equipment-menu.feedback.subject",
                        "menu.npc-equipment-menu.feedback.dragged", "item", MaterialCatalog.prettyName(held.material()),
                        "count", dressed);
            }
        }
    }

    /**
     * ChestMenu cancels every click in the player's inventory, but an item has to reach the cursor first. Only left, right and drag
     * are allowed; shift-click and double-click would pull at tiles that are not items.
     */
    @Override
    public void handleClickPlayerInventoryWhileOpen(InventoryPreClickEvent event) {
        Click click = event.getClick();
        boolean movesWithinOwnInventory = click instanceof Click.Left
                || click instanceof Click.Right
                || click instanceof Click.Drag;
        if (!movesWithinOwnInventory) {
            event.setCancelled(true);
        }
    }

    private EquipmentSlot at(int slot) {
        int index = slot - FIRST_SLOT;
        return index >= 0 && index < SLOTS.length ? SLOTS[index] : null;
    }

    private final class SlotButton implements ChestButton {

        private final EquipmentSlot equipmentSlot;

        private SlotButton(EquipmentSlot equipmentSlot) {
            this.equipmentSlot = equipmentSlot;
        }

        @Override
        public void clickButton(Player player, ButtonClick click) {
            if (click.isRightClick()) {
                clear(player, equipmentSlot);
                return;
            }
            set(player, equipmentSlot);
        }

        @Override
        public ItemStack renderButton(Player player) {
            ItemStack worn = npc.getEquipment(equipmentSlot);
            boolean empty = worn == null || worn.isAir();

            Lore lore = new Lore();
            lore.add(Strings.text("menu.npc-equipment-menu.slot.worn-on", "slot", label(equipmentSlot).toLowerCase()));
            lore.addEmpty();
            lore.add(empty
                    ? Strings.text("menu.npc-equipment-menu.slot.empty")
                    : Strings.text("menu.npc-equipment-menu.slot.wearing", "material", MaterialCatalog.prettyName(worn.material())));
            lore.addEmpty();
            lore.add(Strings.text("menu.npc-equipment-menu.slot.put-cta"));
            if (!empty) {
                lore.add(Strings.text("menu.npc-equipment-menu.slot.take-off-cta"));
            }
            // The worn item itself, so an enchanted helmet looks enchanted; a leather stand-in when empty.
            ItemStack icon = empty ? ItemStack.of(placeholder(equipmentSlot)) : worn;
            return MenuStack.extraLore(icon, lore)
                    .name(MiniText.mm("<title>" + label(equipmentSlot)))
                    .hideFlags()
                    .build();
        }
    }

    private void set(Player player, EquipmentSlot equipmentSlot) {
        ItemStack held = player.getInventory().getCursorItem();
        if (held == null || held.isAir()) {
            Sounds.fail(player);
            player.sendActionBar(MiniText.mm(
                    Strings.text("menu.npc-equipment-menu.pickup-first")));
            return;
        }
        // One copy: the player keeps what they were holding.
        npc.setEquipment(equipmentSlot, held.withAmount(1));
        Sounds.success(player);
        announceWorn(player, held, equipmentSlot);
        rerender(player, equipmentSlot);
    }

    private void clear(Player player, EquipmentSlot equipmentSlot) {
        ItemStack worn = npc.getEquipment(equipmentSlot);
        if (worn == null || worn.isAir()) {
            Sounds.fail(player);
            return;
        }
        npc.setEquipment(equipmentSlot, ItemStack.AIR);
        Sounds.click(player);
        Msg.changed(player, Msg.WARN, "menu.npc-equipment-menu.feedback.subject",
                "menu.npc-equipment-menu.feedback.removed", "slot", label(equipmentSlot).toLowerCase());
        rerender(player, equipmentSlot);
    }

    private void announceWorn(Player player, ItemStack item, EquipmentSlot equipmentSlot) {
        Msg.changed(player, Msg.SUCCESS, "menu.npc-equipment-menu.feedback.subject",
                "menu.npc-equipment-menu.feedback.worn", "item", MaterialCatalog.prettyName(item.material()),
                "slot", label(equipmentSlot).toLowerCase());
    }

    private void rerender(Player player, EquipmentSlot equipmentSlot) {
        for (int i = 0; i < SLOTS.length; i++) {
            if (SLOTS[i] == equipmentSlot) {
                ChestMenuInv.rerenderButton(FIRST_SLOT + i, player);
                return;
            }
        }
    }

    private static Material placeholder(EquipmentSlot equipmentSlot) {
        return switch (equipmentSlot) {
            case HELMET -> Material.LEATHER_HELMET;
            case CHESTPLATE -> Material.LEATHER_CHESTPLATE;
            case LEGGINGS -> Material.LEATHER_LEGGINGS;
            case BOOTS -> Material.LEATHER_BOOTS;
            case OFF_HAND -> Material.SHIELD;
            default -> Material.WOODEN_SWORD;
        };
    }

    private static String label(EquipmentSlot equipmentSlot) {
        return switch (equipmentSlot) {
            case HELMET -> Strings.text("menu.npc-equipment-menu.label.head");
            case CHESTPLATE -> Strings.text("menu.npc-equipment-menu.label.chest");
            case LEGGINGS -> Strings.text("menu.npc-equipment-menu.label.legs");
            case BOOTS -> Strings.text("menu.npc-equipment-menu.label.feet");
            case MAIN_HAND -> Strings.text("menu.npc-equipment-menu.label.main-hand");
            case OFF_HAND -> Strings.text("menu.npc-equipment-menu.label.off-hand");
            default -> equipmentSlot.name();
        };
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.NPCS);
    }
}
