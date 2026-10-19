package com.mythicmc.sandboxmc.core.gui;

import com.mythicmc.sandboxmc.core.auth.Names;
import com.mythicmc.sandboxmc.core.text.CoreStrings;
import com.mythicmc.sandboxmc.core.gui.builtin.StaticButton;
import com.mythicmc.sandboxmc.core.gui.pagination.NextPageButton;
import com.mythicmc.sandboxmc.core.gui.pagination.PreviousPageButton;
import com.mythicmc.sandboxmc.core.gui.util.CommonReg;
import com.mythicmc.sandboxmc.core.sound.Sounds;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import net.kyori.adventure.text.Component;
import net.minestom.server.command.CommandSender;
import net.minestom.server.entity.Player;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public abstract class ChestMenu implements ChestButton {
    private static final Logger LOG = LoggerFactory.getLogger(ChestMenu.class);

    protected final ChestSize size;
    private Function<Player, Component> titleFunction;
    private boolean loaded;
    private final Map<Integer, ChestButton> buttons = new HashMap<>();

    protected ChestMenu(String title) {
        this(title, ChestSize.SIX);
    }

    protected ChestMenu(String title, ChestSize size) {
        this.size = size;
        this.titleFunction = _ -> MiniText.mm(title);
    }

    protected void setTitleFunction(Function<Player, Component> titleFunction) {
        this.titleFunction = titleFunction;
    }

    private com.mythicmc.sandboxmc.core.gui.breadcrumb.BreadcrumbButton breadcrumbs =
            new com.mythicmc.sandboxmc.core.gui.breadcrumb.BreadcrumbButton(Material.BREAD);

    protected void setBreadcrumbs(Material icon, String title, String actionMM) {
        this.breadcrumbs = new com.mythicmc.sandboxmc.core.gui.breadcrumb.BreadcrumbButton(icon).with(title, actionMM);
        this.titleFunction = _ -> MiniText.mm(title);
    }

    protected void setBreadcrumbs(ChestMenu parent, String title, String actionMM) {
        // A menu opened straight from a tool (e.g. the Tinker block menu) has no parent, so start a
        // fresh breadcrumb trail instead of dereferencing a null parent. Kloon guarded this; the port
        // had dropped the check, which crashed the Tinker edit menu on open.
        if (parent == null) {
            setBreadcrumbs(Material.BREAD, title, actionMM);
            return;
        }
        this.breadcrumbs = parent.getBreadcrumbs().with(title, actionMM);
        this.titleFunction = breadcrumbs::generateTitle;
    }

    public com.mythicmc.sandboxmc.core.gui.breadcrumb.BreadcrumbButton getBreadcrumbs() {
        return breadcrumbs;
    }

    public final void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        registerButtons();
    }

    public final ChestMenu reload() {
        buttons.clear();
        loaded = false;
        load();
        return this;
    }

    protected abstract void registerButtons();

    /**
     * Who may open this menu. Abstract on purpose: a menu that does not declare a gate does not
     * compile, so the gate cannot be forgotten the way a caller-side check can. Enforced once, in
     * {@link #display(Player)}, which is the only path any menu opens through. See {@link MenuGate}
     * for the three kinds and why an opt-out has to carry a reason.
     */
    protected abstract MenuGate gate();

    protected final CommonReg reg() {
        return new CommonReg(this, this::reg);
    }

    protected final void reg(int slot, Function<Integer, ChestButton> slotToButton) {
        reg(slot, slotToButton.apply(slot));
    }

    protected final void reg(int slot, ChestButton button) {
        if (slot < 0 || slot >= size.getMaxSlots()) {
            LOG.warn("Tried putting button {} outside of {} at slot {}", button.getClass(), size.name(), slot);
            return;
        }
        buttons.put(slot, button);
    }

    @Nullable
    public final ChestButton getButton(int slot) {
        return buttons.get(slot);
    }

    public final void display(CommandSender sender) {
        if (sender instanceof Player player) {
            display(player);
        } else {
            sender.sendMessage(MiniText.mm(CoreStrings.text("gui.players-only")));
        }
    }

    public final ChestMenu display(Player player) {
        // The gate is checked before the redirect: a menu must not be able to hand a refused player
        // to another menu, and the redirect target checks its own gate when it displays anyway.
        if (!gate().allows(player)) {
            refuse(player);
            return this;
        }
        ChestMenu redirect = getRedirectOnDisplay(player);
        if (redirect != null) {
            return redirect.display(player);
        }
        load();
        ChestMenuInv inventory = new ChestMenuInv(size.getInventoryType(), windowTitle(player), this);
        render(inventory, player);
        player.openInventory(inventory);
        return this;
    }

    /**
     * Whether {@code slot} is real storage the player may put items into and take them out of, rather
     * than a button.
     *
     * <p>Default false for every slot, which is the safe answer: a menu inventory is transient, so
     * anything left in one when it closes is gone. A menu that opts a slot in is promising that the
     * slot's contents live somewhere else (an NPC's equipment, say) and that it mirrors them, so
     * there is nothing to lose when the inventory goes away.</p>
     *
     * <p>Opting in also means the client's own prediction is correct, which is the real reason this
     * exists. Cancelling the click and then moving the item by hand leaves the client showing one
     * thing and the server holding another until something forces a resync, and it makes dragging
     * across slots behave like nothing happened.</p>
     */
    protected boolean acceptsItems(int slot) {
        return false;
    }

    /**
     * The click this menu was last handed, so the same click is only ever handled once.
     *
     * <p>More than one router can hear one event, and when two did, each click fired its button
     * twice. Today {@code BuildToolListeners} is the only router; this keeps a second one safe. A
     * race between two players on a shared menu can only fail towards the old double handling, never
     * drop a click, because two different events are never the same object.</p>
     */
    private InventoryPreClickEvent lastClick;

    /** Whether this is the first router to hand {@code event} to this menu. */
    final boolean claim(InventoryPreClickEvent event) {
        if (event == lastClick) {
            return false;
        }
        lastClick = event;
        return true;
    }

    public final void handleClickMenuInventory(InventoryPreClickEvent event) {
        // A drag has no single slot. Click.slot() is a default method returning -999 for every click
        // that isn't one-slot, and Click.Drag does not override it - it carries slots(), a list - so
        // asking getSlot() what a drag touched answers -999, which is no storage slot, and every drag
        // across a storage row was cancelled. Ask the list instead.
        if (event.getClick() instanceof Click.Drag drag) {
            // Window space: below the inventory's size is this menu, at or above it is the player's
            // own inventory, which is theirs to drag through. Reject the whole gesture the moment it
            // touches a button - one drag is one click here, so there is no half of it to allow.
            int menuSlots = event.getInventory().getSize();
            List<Integer> ownSlots = drag.slots().stream().filter(slot -> slot < menuSlots).toList();
            // Non-empty on purpose: allMatch is true for an empty list, and a drag that reached this
            // menu having touched none of its slots must not be read as one that touched only storage.
            if (!ownSlots.isEmpty() && ownSlots.stream().allMatch(this::acceptsItems)) {
                onStorageClick(event);
                return;
            }
            // The gesture touched a button, so the client's prediction must not stand: cancel it,
            // then hand the buttons it crossed to the menu. A menu whose tiles are the thing being
            // set (an NPC's armour, say) can apply a drag across them itself, which is the only way
            // to drag onto a tile at all - a cancelled drag fires no button click of its own.
            event.setCancelled(true);
            onButtonDrag(event, ownSlots);
            return;
        }
        // A storage slot is left uncancelled so the client places, swaps and drags into it exactly as
        // it would a chest. The owning menu mirrors the result; see acceptsItems.
        if (acceptsItems(event.getSlot())) {
            onStorageClick(event);
            return;
        }
        // Everything else is a button, and a menu inventory is never storage. Cancel even empty-slot
        // clicks so cursor items and shift-clicked player items cannot enter this transient inventory
        // and disappear on reload.
        event.setCancelled(true);
        ChestButton button = buttons.get(event.getSlot());
        if (button == null) {
            return;
        }
        // Menu sounds: the page arrows turn a page, every other button clicks.
        event.getPlayer().playSound(button instanceof NextPageButton || button instanceof PreviousPageButton
                ? Menu.PAGE_SOUND : Menu.CLICK_SOUND);
        button.clickButton(event.getPlayer(), new ButtonClick(event.getPlayer(), event.getClick()));
    }

    /**
     * A click landed on a slot {@link #acceptsItems} allows. Not cancelled, so the item has not moved
     * yet when this runs: read the result on the following tick. Override to mirror the slot.
     */
    protected void onStorageClick(InventoryPreClickEvent event) {
    }

    /**
     * A drag crossed one or more of this menu's button slots. Already cancelled, so nothing has
     * moved and the menu owns what happens next: read the cursor and apply the drag as the tiles
     * mean it. {@code slots} holds only this menu's slots, in the order the client sent them, so a
     * drag that also crossed the player's own inventory reports just the tiles it touched.
     *
     * <p>Default does nothing, which is the old behaviour: a drag onto buttons is refused.</p>
     */
    protected void onButtonDrag(InventoryPreClickEvent event, List<Integer> slots) {
    }

    public void handleClickPlayerInventoryWhileOpen(InventoryPreClickEvent event) {
        // Subclasses that use player-inventory clicks as pickers override this method; ordinary menus
        // must cancel movement by default, especially shift-click into their empty top slots.
        event.setCancelled(true);
    }

    @Nullable
    public ChestMenu getRedirectOnDisplay(Player player) {
        return null;
    }

    public final void render(Inventory inventory, Player player) {
        for (int slot = 0; slot < size.getMaxSlots(); ++slot) {
            ChestButton button = buttons.get(slot);
            inventory.setItemStack(slot, button == null ? ItemStack.AIR : render(slot, button, player));
        }
        inventory.setTitle(windowTitle(player));
    }

    public final ItemStack render(int slot, @Nullable ChestButton button, Player player) {
        if (button == null) {
            return ItemStack.AIR;
        }
        try {
            ItemStack item = button.renderButton(player);
            return item == null ? fallback("Default: " + button.getClass().getSimpleName()) : item;
        } catch (Throwable t) {
            LOG.error("Error rendering {} in {} at slot {}", button.getClass(), getClass(), slot, t);
            return fallback("Error");
        }
    }

    /** The title as the window shows it: {@link #generateTitle} through {@link MenuTitles}. */
    public final Component windowTitle(Player player) {
        return MenuTitles.decorate(size.getInventoryType(), generateTitle(player));
    }

    public final Component generateTitle(Player player) {
        try {
            return titleFunction.apply(player);
        } catch (Throwable t) {
            LOG.error("Error generating title in {}", getClass(), t);
            return Component.text("TITLE ERROR");
        }
    }

    public ChestSize size() {
        return size;
    }

    @Override
    public void clickButton(Player player, ButtonClick click) {
        display(player);
    }

    @Override
    public ItemStack renderButton(Player player) {
        return new ItemBuilder2(Material.CHERRY_CHEST_BOAT)
                .name(generateTitle(player))
                .lore(List.of(MiniText.mm(CoreStrings.text(player, "gui.click-open"))))
                .build();
    }

    protected StaticButton staticButton(Material material, String name) {
        return new StaticButton(new ItemBuilder2(material).name(name));
    }

    /**
     * A refused open. Closes whatever is open (a Back button that leads somewhere refused must not
     * leave the player staring at the menu they came from), and says so on the action bar rather
     * than in chat, since this is a click response and not a conversation.
     *
     * <p>The line is deliberately the generic one and not {@link MenuGate#refusal()}. A menu open is
     * usually a misclick, so it gets the short version; a command that opens a menu checks the gate
     * itself first and says the specific sentence, which is the route a player who actually meant it
     * comes in through.</p>
     */
    private void refuse(Player player) {
        LOG.debug("Refused {} for {}: gate is {}", getClass().getSimpleName(), Names.real(player), gate().why());
        player.closeInventory();
        Sounds.failure(player);
        player.sendActionBar(MiniText.mm(CoreStrings.text(player, "gui.cannot-open")));
    }

    private static ItemStack fallback(String name) {
        return new ItemBuilder2(Material.BARRIER).name("<red>" + name).build();
    }
}
