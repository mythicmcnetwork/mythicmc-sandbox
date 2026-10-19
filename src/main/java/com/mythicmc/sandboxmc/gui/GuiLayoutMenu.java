package com.mythicmc.sandboxmc.gui;

import com.mythicmc.sandboxmc.menu.ChestSizes;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.menu.ConfirmMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.text.Text;
import net.kyori.adventure.text.Component;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.event.inventory.InventoryCloseEvent;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;

import java.util.function.Consumer;

/**
 * The slot grid is the real menu (indices map one-to-one). ChestMenu has no close hook, so one global listener
 * reopens the settings menu when, a tick later, the player has no menu open: that distinguishes Esc from navigation.
 */
public final class GuiLayoutMenu extends ChestMenu {

    private static volatile boolean listenerRegistered = false;

    private final Engine engine;
    private final House house;
    private final GuiStore guis;
    private final ComponentStore components;
    private final CustomGui gui;
    private final int carrying;
    private final boolean copying;

    public GuiLayoutMenu(Engine engine, House house, GuiStore guis, ComponentStore components, CustomGui gui) {
        this(engine, house, guis, components, gui, -1, false);
    }

    private GuiLayoutMenu(Engine engine, House house, GuiStore guis, ComponentStore components, CustomGui gui,
                          int carrying, boolean copying) {
        super(carrying < 0
                        ? Strings.text("gui.gui-layout-menu.title.default", "id", gui.id)
                        : Strings.text(copying ? "gui.gui-layout-menu.title.copying" : "gui.gui-layout-menu.title.moving",
                                "slot", carrying),
                ChestSizes.ofRows(gui.rows()));
        this.engine = engine;
        this.house = house;
        this.guis = guis;
        this.components = components;
        this.gui = gui;
        this.carrying = carrying;
        this.copying = copying;
        ensureCloseListener();
    }

    private static void ensureCloseListener() {
        if (listenerRegistered) {
            return;
        }
        synchronized (GuiLayoutMenu.class) {
            if (listenerRegistered) {
                return;
            }
            listenerRegistered = true;
            MinecraftServer.getGlobalEventHandler().addListener(InventoryCloseEvent.class, event -> {
                if (!(event.getInventory() instanceof ChestMenuInv inv)
                        || !(inv.getMenu() instanceof GuiLayoutMenu layout)) {
                    return;
                }
                Player player = event.getPlayer();
                player.scheduler().scheduleNextTick(() -> {
                    if (player.getInstance() != null && player.getOpenInventory() == null) {
                        layout.openSettings(player);
                    }
                });
            });
        }
    }

    private void openSettings(Player player) {
        new GuiEditMenu(engine, house, guis, components, gui).display(player);
    }

    @Override
    protected void registerButtons() {
        int canvasSize = size.getMaxSlots();
        for (int i = 0; i < canvasSize; i++) {
            int slot = i;
            GuiSlot guiSlot = gui.slots().get(slot);
            boolean empty = guiSlot == null || guiSlot.componentId == null;
            GuiComponent component = empty ? null : components.get(house, guiSlot.componentId);
            if (carrying >= 0) {
                ItemStack base = empty ? emptyMarker(slot)
                        : component == null ? missingMarker(slot, guiSlot.componentId)
                        : componentLook(slot, guiSlot, component);
                reg(slot, new LayoutButton(carryingTile(slot, base, empty), click -> drop(click.player(), slot)));
                continue;
            }
            if (empty) {
                reg(slot, new LayoutButton(emptyTile(slot), click -> {
                    if (click.isRightClick()) {
                        openPresets(click.player(), slot);
                    } else {
                        placeAt(slot).accept(click.player());
                    }
                }));
                continue;
            }
            ItemStack tile = component == null
                    ? missingTile(slot, guiSlot.componentId)
                    : filledTile(slot, guiSlot, component);
            reg(slot, new LayoutButton(tile, click -> {
                Player p = click.player();
                if (click.isSneakClick()) {
                    Sounds.click(p);
                    new GuiLayoutMenu(engine, house, guis, components, gui, slot, click.isRightClick()).display(p);
                } else if (click.isRightClick()) {
                    confirmClear(p, slot);
                } else {
                    openSlot(p, slot);
                }
            }));
        }
    }

    private record LayoutButton(ItemStack item, Consumer<ButtonClick> onClick) implements ChestButton {
        @Override
        public void clickButton(Player player, ButtonClick click) {
            onClick.accept(click);
        }

        @Override
        public ItemStack renderButton(Player player) {
            return item;
        }
    }

    private void drop(Player player, int target) {
        if (target == carrying) {
            Sounds.click(player);
            reopen(player);
            return;
        }
        GuiSlot source = gui.slots().get(carrying);
        GuiSlot existing = gui.slots().get(target);
        if (source == null) {
            Sounds.fail(player);
            reopen(player);
            return;
        }
        if (copying) {
            if (existing != null && existing.componentId != null) {
                Sounds.fail(player);
                return;
            }
            gui.slots().put(target, source.copy());
        } else {
            gui.slots().put(target, source);
            if (existing == null) {
                gui.slots().remove(carrying);
            } else {
                gui.slots().put(carrying, existing);
            }
        }
        guis.save(house);
        Sounds.success(player);
        Msg.changed(player, Msg.SUCCESS, "gui.gui-layout-menu.feedback.subject",
                copying ? "gui.gui-layout-menu.feedback.copied" : "gui.gui-layout-menu.feedback.moved",
                "id", MiniText.escape(gui.id), "from", carrying, "to", target);
        reopen(player);
    }

    private ItemStack carryingTile(int slot, ItemStack base, boolean empty) {
        ItemBuilder2 builder = new ItemBuilder2(base);
        Lore lore = new Lore();
        if (slot == carrying) {
            lore.add(Strings.text("gui.gui-layout-menu.slot-label", "slot", slot));
            lore.addEmpty();
            lore.add(Strings.text("gui.gui-layout-menu.carrying-tile.put-back"));
            builder.glowing();
        } else if (copying && !empty) {
            lore.add(Strings.text("gui.gui-layout-menu.slot-label", "slot", slot));
            lore.addEmpty();
            lore.add(Strings.text("gui.gui-layout-menu.carrying-tile.copy-into-empty"));
        } else {
            lore.add(Strings.text("gui.gui-layout-menu.slot-label", "slot", slot));
            lore.addEmpty();
            lore.add(copying ? Strings.text("gui.gui-layout-menu.carrying-tile.copy-here")
                    : empty ? Strings.text("gui.gui-layout-menu.carrying-tile.move-here")
                    : Strings.text("gui.gui-layout-menu.carrying-tile.swap-here"));
        }
        return builder.lore(lore).build();
    }

    private void openPresets(Player player, int slot) {
        new ComponentPresetMenu(engine, house, components, placeComponent(slot), this::reopen,
                Strings.text("gui.gui-layout-menu.open-presets.title", "id", gui.id)).display(player);
    }

    private java.util.function.BiConsumer<Player, GuiComponent> placeComponent(int slot) {
        return (p, component) -> {
            gui.slots().put(slot, new GuiSlot(component.id));
            guis.save(house);
            Sounds.success(p);
            Msg.changed(p, Msg.SUCCESS, "gui.gui-layout-menu.feedback.subject", "gui.gui-layout-menu.feedback.placed",
                    "id", MiniText.escape(gui.id), "slot", slot, "component", MiniText.escape(component.id));
            reopen(p);
        };
    }

    private ItemStack emptyMarker(int slot) {
        Component name = MiniText.mm(Strings.text("gui.gui-layout-menu.empty-marker.name", "slot", slot));
        return MenuStack.of(Material.LIGHT_GRAY_STAINED_GLASS_PANE, name, new Lore());
    }

    private ItemStack emptyTile(int slot) {
        Lore lore = new Lore();
        lore.add(Strings.text("gui.gui-layout-menu.empty-tile.lore.rcta"));
        lore.add(Strings.text("gui.gui-layout-menu.empty-tile.lore.lcta"));
        return new ItemBuilder2(emptyMarker(slot)).lore(lore).build();
    }

    private ItemStack filledTile(int slot, GuiSlot guiSlot, GuiComponent component) {
        return new ItemBuilder2(componentLook(slot, guiSlot, component)).lore(filledLore(slot, guiSlot, component)).build();
    }

    private Lore filledLore(int slot, GuiSlot guiSlot, GuiComponent component) {
        boolean overridden = !guiSlot.conditions().isEmpty() || !guiSlot.onPass().isEmpty()
                || !guiSlot.onFail().isEmpty();
        Lore lore = new Lore();
        lore.add(Strings.text("gui.gui-layout-menu.slot-label", "slot", slot));
        lore.add(Strings.text(overridden ? "gui.gui-layout-menu.filled-lore.component-overridden"
                : "gui.gui-layout-menu.filled-lore.component", "id", component.id));
        lore.addEmpty();
        lore.add(Strings.text("gui.gui-layout-menu.sneak-hint"));
        lore.add(Strings.text("gui.gui-layout-menu.click-to-clear"));
        lore.add(Strings.text("gui.gui-layout-menu.filled-lore.configure"));
        return lore;
    }

    private ItemStack componentLook(int slot, GuiSlot guiSlot, GuiComponent component) {
        boolean head = component.material() == Material.PLAYER_HEAD
                && component.headTexture != null && !component.headTexture.isBlank();
        ItemBuilder2 builder = head ? MenuStack.ofHead(component.headTexture) : MenuStack.of(component.material());

        Component name = (component.name == null || component.name.isBlank())
                ? MiniText.mm("<white>" + component.id) : Text.color(component.name);

        builder.name(name);
        if (component.glow) {
            builder.glowing();
        }
        return builder.build();
    }

    private ItemStack missingMarker(int slot, String componentId) {
        Component name = MiniText.mm(Strings.text("gui.gui-layout-menu.missing-marker.name"));
        return MenuStack.of(Material.BARRIER, name, new Lore());
    }

    private ItemStack missingTile(int slot, String componentId) {
        Lore lore = new Lore();
        lore.add(Strings.text("gui.gui-layout-menu.slot-label", "slot", slot));
        lore.add(Strings.text("gui.gui-layout-menu.missing-tile.wants", "id", MiniText.escape(componentId)));
        lore.addEmpty();
        lore.add(Strings.text("gui.gui-layout-menu.sneak-hint"));
        lore.add(Strings.text("gui.gui-layout-menu.click-to-clear"));
        lore.add(Strings.text("gui.gui-layout-menu.missing-tile.repick"));
        return new ItemBuilder2(missingMarker(slot, componentId)).lore(lore).build();
    }

    private Consumer<Player> placeAt(int slot) {
        return player -> new ComponentPickerMenu(engine, house, components, 0,
                placeComponent(slot), this::reopen).display(player);
    }

    private void openSlot(Player player, int slot) {
        new SlotEditMenu(engine, house, guis, components, gui, slot).display(player);
    }

    private void confirmClear(Player player, int slot) {
        ItemStack question = new ItemBuilder(Material.fromKey("minecraft:lava_bucket"))
                .name(Strings.text("gui.gui-layout-menu.confirm-clear.name", "slot", slot))
                .lore(Strings.lines("gui.gui-layout-menu.confirm-clear.lore")).build();
        new ConfirmMenu(Strings.text("gui.gui-layout-menu.confirm-clear.title"), question,
                p -> {
                    gui.slots().remove(slot);
                    guis.save(house);
                    Sounds.success(p);
                    Msg.changed(p, Msg.WARN, "gui.gui-layout-menu.feedback.subject", "gui.gui-layout-menu.feedback.cleared",
                            "id", MiniText.escape(gui.id), "slot", slot);
                    reopen(p);
                },
                this::reopen).open(player);
    }

    private void reopen(Player player) {
        new GuiLayoutMenu(engine, house, guis, components, gui).display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
