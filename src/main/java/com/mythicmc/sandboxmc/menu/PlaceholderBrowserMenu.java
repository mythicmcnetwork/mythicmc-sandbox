package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.pagination.MenuPagination;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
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

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class PlaceholderBrowserMenu extends ChestMenu {

    private record Category(String prefix, String colour, String icon) {
    }

    // Order here is the order categories appear in the grid. "" is the catch-all (matched last).
    private static final List<Category> CATEGORIES = List.of(
            new Category("house_", "#FF9E6B", "minecraft:oak_door"),
            new Category("player_", "#7BE05D", "minecraft:name_tag"),
            new Category("server_", Style.SERVER, "minecraft:beacon"),
            new Category("gstat_", "#FFD27A", "minecraft:gold_block"),
            new Category("stat_", Style.STAR, "minecraft:gold_ingot"),
            new Category("particle_", "#FF7AC0", "minecraft:firework_rocket"),
            new Category("npc_", "#8FE3FF", "minecraft:armor_stand"),
            new Category("function_", "#EAD94C", "minecraft:book"),
            new Category("dialogue_", "#B58BFF", "minecraft:writable_book"),
            new Category("guestbook_", "#E8C07D", "minecraft:writable_book"),
            new Category("", "#9B8BFD", "minecraft:paper"));

    private final MenuPagination pagination;

    public static void openFor(Player player) {
        if (SandboxServices.editableHouse(player, Capability.OPEN_MENU) == null) {
            Sounds.fail(player);
            return;
        }
        new PlaceholderBrowserMenu(0).open(player);
    }

    private PlaceholderBrowserMenu(int page) {
        super(Strings.text("menu.placeholder-browser-menu.title"));
        this.pagination = new MenuPagination(this, ChestLayouts.INSIDE);
        setTitleFunction(p -> pagination.titleWithPages(MiniText.mm(Strings.text("menu.placeholder-browser-menu.title"))));
    }

    public void open(Player player) {
        display(player);
    }

    private static List<Placeholders.Entry> sortedByCategory() {
        List<Placeholders.Entry> entries = new ArrayList<>(Placeholders.listed());
        entries.sort(Comparator
                .comparingInt((Placeholders.Entry e) -> categoryIndex(e.id()))
                .thenComparing(Placeholders.Entry::id));
        return entries;
    }

    private static int categoryIndex(String id) {
        for (int i = 0; i < CATEGORIES.size(); i++) {
            String prefix = CATEGORIES.get(i).prefix();
            if (!prefix.isEmpty() && id.startsWith(prefix)) {
                return i;
            }
        }
        return CATEGORIES.size() - 1;
    }

    private static Category categoryOf(String id) {
        return CATEGORIES.get(categoryIndex(id));
    }

    @Override
    protected void registerButtons() {
        pagination.distribute(sortedByCategory(), (slot, entry) -> row(entry), this::reg);

        reg(size.bottomCenter() - 1, new DecorTileButton(
                new ItemBuilder2(Material.ARROW)
                        .name(MiniText.mm(Strings.text("menu.placeholder-browser-menu.back.name")))
                        .build(),
                p -> new HouseManageMenu().open(p)));
        reg(size.bottomCenter(), new DecorTileButton(MenuBar.close(), Player::closeInventory));
    }

    private ChestButton row(Placeholders.Entry entry) {
        Category category = categoryOf(entry.id());
        String token = "%" + entry.id() + "%";
        Component nowLine = MiniText.mm(Strings.text("menu.placeholder-browser-menu.now-label"))
                .append(Text.color(previewValue(null, entry)));

        Lore lore = new Lore()
                .wrap("<gray>" + entry.description())
                .addEmpty()
                .add(nowLine)
                .addEmpty()
                .add(Strings.text("menu.placeholder-browser-menu.preview-cta"));

        var item = MenuStack.of(Material.fromKey(category.icon()),
                MiniText.mm("<" + category.colour() + ">" + token), lore);
        return new DecorTileButton(item, player -> onClick(player, entry));
    }

    /** A per-player token renders blank with a null player; the in-chat preview on click shows the real value. */
    private static String previewValue(Player player, Placeholders.Entry entry) {
        String value = Placeholders.setPlaceholders(player, "%" + entry.id() + "%");
        return value == null || value.isBlank() ? Strings.text("menu.placeholder-browser-menu.per-player") : value;
    }

    private void onClick(Player player, Placeholders.Entry entry) {
        String token = "%" + entry.id() + "%";
        Component hover = MiniText.mm("<white>" + entry.description())
                .append(Component.newline())
                .append(MiniText.mm(Strings.text("menu.placeholder-browser-menu.copy-cta", "token", token)));
        Component line = Msg.plain(Msg.INFO, "<aqua>")
                .append(MiniText.mm("<green>" + token)
                        .hoverEvent(HoverEvent.showText(hover))
                        .clickEvent(ClickEvent.copyToClipboard(token)))
                .append(MiniText.mm("<dark_gray>: <gray>"))
                .append(Placeholders.render(player, token));
        player.sendMessage(line);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.OPEN_MENU);
    }
}
