package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.pagination.MenuPagination;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.placeholder.Placeholders;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.text.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.Comparator;
import java.util.List;

public final class PlaceholderBrowserMenu extends ChestMenu {

    private record Category(String prefix, String colour, Material icon) {
    }

    // Order here is the order categories appear in the grid. "" is the catch-all (matched last).
    private static final List<Category> CATEGORIES = List.of(
            new Category("house_", "#FF9E6B", Material.OAK_DOOR),
            new Category("player_", "#7BE05D", Material.NAME_TAG),
            new Category("server_", Style.SERVER, Material.BEACON),
            new Category("gstat_", "#FFD27A", Material.GOLD_BLOCK),
            new Category("stat_", Style.STAR, Material.GOLD_INGOT),
            new Category("particle_", "#FF7AC0", Material.FIREWORK_ROCKET),
            new Category("npc_", "#8FE3FF", Material.ARMOR_STAND),
            new Category("function_", "#EAD94C", Material.BOOK),
            new Category("dialogue_", "#B58BFF", Material.WRITABLE_BOOK),
            new Category("guestbook_", "#E8C07D", Material.WRITABLE_BOOK),
            new Category("", "#9B8BFD", Material.PAPER));

    private final MenuPagination pagination = new MenuPagination(this, ChestLayouts.INSIDE);

    public static void openFor(Player player) {
        if (SandboxServices.editableHouse(player, Capability.OPEN_MENU) == null) {
            Sounds.fail(player);
            return;
        }
        new PlaceholderBrowserMenu().display(player);
    }

    private PlaceholderBrowserMenu() {
        super(Strings.text("menu.placeholder-browser-menu.title"));
        setTitleFunction(p -> pagination.titleWithPages(MiniText.mm(Strings.text("menu.placeholder-browser-menu.title"))));
    }

    private static int categoryIndex(String id) {
        for (int i = 0; i < CATEGORIES.size() - 1; i++) {
            if (id.startsWith(CATEGORIES.get(i).prefix())) {
                return i;
            }
        }
        return CATEGORIES.size() - 1;
    }

    @Override
    protected void registerButtons() {
        List<Placeholders.Entry> entries = Placeholders.listed().stream()
                .sorted(Comparator.comparingInt((Placeholders.Entry e) -> categoryIndex(e.id()))
                        .thenComparing(Placeholders.Entry::id))
                .toList();
        pagination.distribute(entries, (slot, entry) -> row(entry), this::reg);
        reg(size.bottomCenter() - 1, TileButton.any(MenuBar.arrow(Strings.text("menu.placeholder-browser-menu.back.name")),
                p -> new HouseManageMenu().open(p)));
        reg(size.bottomCenter(), TileButton.any(MenuBar.close(), Player::closeInventory));
    }

    private static TileButton row(Placeholders.Entry entry) {
        Category category = CATEGORIES.get(categoryIndex(entry.id()));
        String token = "%" + entry.id() + "%";
        // A per-player token renders blank with a null player; the in-chat preview on click shows the real value.
        String preview = Placeholders.setPlaceholders(null, token);
        Lore lore = MenuBar.wrapped("<gray>" + entry.description(), "")
                .add(MiniText.mm(Strings.text("menu.placeholder-browser-menu.now-label")).append(Text.color(
                        preview == null || preview.isBlank() ? Strings.text("menu.placeholder-browser-menu.per-player") : preview)))
                .addEmpty()
                .add(Strings.text("menu.placeholder-browser-menu.preview-cta"));
        return TileButton.any(MenuBar.tile(category.icon(), "<" + category.colour() + ">" + token, lore),
                player -> showInChat(player, entry, token));
    }

    private static void showInChat(Player player, Placeholders.Entry entry, String token) {
        Component hover = MiniText.mm("<white>" + entry.description())
                .append(Component.newline())
                .append(MiniText.mm(Strings.text("menu.placeholder-browser-menu.copy-cta", "token", token)));
        player.sendMessage(Msg.plain(Msg.INFO, "<aqua>")
                .append(MiniText.mm("<green>" + token)
                        .hoverEvent(HoverEvent.showText(hover))
                        .clickEvent(ClickEvent.copyToClipboard(token)))
                .append(MiniText.mm("<dark_gray>: <gray>"))
                .append(Placeholders.render(player, token)));
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.OPEN_MENU);
    }
}
