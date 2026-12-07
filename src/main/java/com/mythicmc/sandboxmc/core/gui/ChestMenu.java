package com.mythicmc.sandboxmc.core.gui;

import com.mythicmc.sandboxmc.core.auth.Names;
import com.mythicmc.sandboxmc.core.text.CoreStrings;
import com.mythicmc.sandboxmc.core.gui.pagination.NextPageButton;
import com.mythicmc.sandboxmc.core.gui.pagination.PreviousPageButton;
import com.mythicmc.sandboxmc.core.gui.util.CommonReg;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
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
    /** The punched-bee buzz; only a refusal plays it, or it stops meaning "no". */
    private static final Sound REFUSAL = Sound.sound(Key.key("entity.bee.hurt"), Sound.Source.PLAYER, 1f, 1f);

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
        // A menu opened straight from a tool has no parent: start a fresh trail.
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

    /** Who may open this menu; abstract so it cannot be forgotten, enforced once in {@link #display(Player)}. */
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
        // Gate before redirect, so a refused player is never handed on to another menu.
        if (!gate().allows(player)) {
            refuse(player);
            return this;
        }
        ChestMenu redirect = getRedirectOnDisplay(player);
        if (redirect != null) {
            return redirect.display(player);
        }
        load();
        ChestMenuInv inventory = new ChestMenuInv(size.getInventoryType(), generateTitle(player), this);
        render(inventory, player);
        player.openInventory(inventory);
        return this;
    }

    /**
     * Whether {@code slot} is real storage rather than a button. A menu that opts a slot in mirrors its contents
     * elsewhere (an NPC's equipment, say) and lets the client's own prediction stand instead of cancelling and resyncing.
     */
    protected boolean acceptsItems(int slot) {
        return false;
    }

    /** The click this menu was last handed, so a click heard by two routers fires its button once. */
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
        // A drag has no single slot (getSlot() answers -999), so ask its slot list. Slots at or above the
        // inventory size are the player's own; a drag touching any button is refused as a whole.
        if (event.getClick() instanceof Click.Drag drag) {
            int menuSlots = event.getInventory().getSize();
            List<Integer> ownSlots = drag.slots().stream().filter(slot -> slot < menuSlots).toList();
            // Non-empty: allMatch is true for an empty list.
            if (!ownSlots.isEmpty() && ownSlots.stream().allMatch(this::acceptsItems)) {
                onStorageClick(event);
                return;
            }
            event.setCancelled(true);
            onButtonDrag(event, ownSlots);
            return;
        }
        if (acceptsItems(event.getSlot())) {
            onStorageClick(event);
            return;
        }
        // Cancel even empty-slot clicks, so no item enters this transient inventory and vanishes on reload.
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
     * A drag crossed this menu's button slots ({@code slots}, in client order). Already cancelled; a menu whose tiles
     * are the thing being set can apply it. Default refuses it.
     */
    protected void onButtonDrag(InventoryPreClickEvent event, List<Integer> slots) {
    }

    public void handleClickPlayerInventoryWhileOpen(InventoryPreClickEvent event) {
        // Pickers override this; everyone else must stop shift-clicks into empty top slots.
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
        inventory.setTitle(generateTitle(player));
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

    /**
     * A refused open: closes whatever is open and says the generic line on the action bar. Commands check the gate
     * first and say the specific {@link MenuGate#refusal()}.
     */
    private void refuse(Player player) {
        LOG.debug("Refused {} for {}: gate is {}", getClass().getSimpleName(), Names.real(player), gate().why());
        player.closeInventory();
        player.playSound(REFUSAL);
        player.sendActionBar(MiniText.mm(CoreStrings.text(player, "gui.cannot-open")));
    }

    private static ItemStack fallback(String name) {
        return new ItemBuilder2(Material.BARRIER).name("<red>" + name).build();
    }
}
