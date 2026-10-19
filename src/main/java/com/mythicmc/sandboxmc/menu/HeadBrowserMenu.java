package com.mythicmc.sandboxmc.menu;

import module java.base;

import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.builtin.StaticButton;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.listing.search.MenuSearch;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.text.CoreStrings;
import com.mythicmc.sandboxmc.head.CustomHead;
import com.mythicmc.sandboxmc.head.HeadCatalog;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.plot.Plots;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import org.jetbrains.annotations.Nullable;

public final class HeadBrowserMenu extends ChestMenu {

    private final @Nullable ChestMenu parent;
    // Pinned at open: a failed load stays failed on this menu, and reopening is the retry.
    private final CompletableFuture<List<CustomHead>> load = HeadCatalog.heads();
    private final MenuList<CustomHead> menuList;

    private HeadBrowserMenu(String query, @Nullable ChestMenu parent) {
        super(Strings.text("menu.head-browser-menu.title"));
        this.parent = parent;
        MenuSearch<CustomHead> search = new MenuSearch<>(CustomHead::name);
        if (query != null && !query.isBlank()) {
            search.setQuery(query.trim());
        }
        this.menuList = new MenuList<>(this, ChestLayouts.INSIDE, this::row).withSearch(search);
        setTitleFunction(p -> menuList.titleWithPages(MiniText.mm(Strings.text("menu.head-browser-menu.title"))));
    }

    public static void openFor(Player player, @Nullable ChestMenu parent) {
        openFor(player, "", parent);
    }

    // Opens at once: while the shared catalog load runs the grid shows a loading tile, then redraws in place.
    public static void openFor(Player player, String query, @Nullable ChestMenu parent) {
        if (!Access.can(player, Capability.BUILD)) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text("menu.head-browser-menu.no-access"));
            return;
        }
        if (!HeadCatalog.configured()) {
            Sounds.fail(player);
            Msg.fail(player, Strings.text("menu.head-browser-menu.not-configured"));
            return;
        }
        HeadBrowserMenu menu = new HeadBrowserMenu(query, parent);
        menu.display(player);
        if (!menu.load.isDone()) {
            menu.load.whenComplete((heads, failure) ->
                    player.scheduler().scheduleNextTick(() -> menu.loaded(player, failure)));
        }
    }

    // Only the menu still on screen redraws, so a burst of opens while loading settles into one redraw.
    private void loaded(Player player, @Nullable Throwable failure) {
        if (!player.isOnline() || ChestMenuInv.getOpenMenu(player) != this) {
            return;
        }
        if (failure != null) {
            Sounds.fail(player);
        }
        ChestMenuInv.rerender(player);
        ChestMenuInv.sendTitle(player);
    }

    @Override
    protected void registerButtons() {
        if (!load.isDone()) {
            reg(22, new StaticButton(MenuStack.of(Material.FEATHER).hideFlags()
                    .name(MiniText.mm(CoreStrings.text("gui.loading"))).build()));
        } else if (load.isCompletedExceptionally()) {
            reg(22, new StaticButton(MenuStack.of(Material.BARRIER,
                    MiniText.mm(Strings.text("menu.head-browser-menu.load-failed.name")),
                    new Lore().wrap(Strings.text("menu.head-browser-menu.load-failed.lore")))));
        } else {
            menuList.distribute(load.join(), this::reg);
        }
        reg().goBack(parent).close(parent);
    }

    private ChestButton row(CustomHead head) {
        ItemStack tile = MenuStack.ofHead(head.textureValue()).hideFlags()
                .name(MiniText.mm("<title>" + MiniText.escape(head.name())))
                .lore(new Lore().add(Strings.text("menu.head-browser-menu.row.cta")))
                .build();
        return new TileButton(tile, player -> give(player, head));
    }

    private static void give(Player player, CustomHead head) {
        ItemStack item = MenuStack.ofHead(head.textureValue())
                .name(MiniText.mm("<white>" + MiniText.escape(head.name())))
                .build();
        if (!Plots.context(player).inventory().addItemStack(item)) {
            Sounds.fail(player);
            Msg.fail(player, Strings.text("menu.head-browser-menu.inventory-full"));
            return;
        }
        Sounds.success(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.BUILD);
    }
}
