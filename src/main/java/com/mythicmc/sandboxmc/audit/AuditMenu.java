package com.mythicmc.sandboxmc.audit;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.listing.filter.MenuFilterGroup;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.support.TimeFmt;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.menu.HouseManageMenu;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.coordinate.Point;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.function.Consumer;

/**
 * The single audit surface (the History screen's audit tile opens it). Reads the in-memory tail.
 */
public final class AuditMenu extends ChestMenu {

    public static final String ICON = "🕮";

    private static final String ALL_LABEL = Strings.text("audit.audit-menu.filter.all");
    private static final String ALL_SYMBOL = "❖";
    private static final String ALL_COLOUR = "#8FE3FF";

    private final House house;
    private final Consumer<Player> back;
    private final MenuList<AuditEvent> list;

    /** Owner-only (an admin passes): the log names who did what in someone's plot. */
    public static void openFor(Player player) {
        openFor(player, p -> new HouseManageMenu().open(p));
    }

    public static void openFor(Player player, Consumer<Player> back) {
        House house = SandboxServices.ownedHouse(player);
        if (house == null) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text("audit.audit-menu.no-house"));
            return;
        }
        new AuditMenu(house, back).display(player);
    }

    public AuditMenu(House house, Consumer<Player> back) {
        super(Strings.text("audit.audit-menu.title"), ChestSize.SIX);
        this.house = house;
        this.back = back;

        MenuFilterGroup<AuditEvent> categories = new MenuFilterGroup<AuditEvent>()
                .addAny(ALL_LABEL);
        for (AuditCategory category : AuditCategory.VALUES) {
            categories.add(category.label(), event -> event.inCategory(category));
        }
        categories.withButton(button -> button
                .withTitle(MiniText.mm(Strings.text("audit.audit-menu.filter.title")))
                .withIcon(Material.SPYGLASS)
                // Own the option list: options already carry a symbol, so the framework's bullet would
                // be a second mark.
                .withOptionLine((filter, selected) -> filterLine(filter.label(), selected)));

        this.list = new MenuList<AuditEvent>(this, ChestLayouts.INSIDE, this::row)
                .withSearch(event -> event.actorName() + " " + (event.target() == null ? "" : event.target()))
                .withFilterGroup(categories);
        setTitleFunction(p -> list.titleWithPages(MiniText.mm(Strings.text("audit.audit-menu.title"))));
    }

    @Override
    protected void registerButtons() {
        list.distribute(AuditLog.tail(house, null), this::reg);
        reg(size.bottomCenter() - 1, new AuditTile(backTile(), back));
        reg(size.bottomCenter(), new com.mythicmc.sandboxmc.build.menu.CloseButton());
    }

    private ChestButton row(AuditEvent event) {
        return new AuditTile(entryTile(event), player -> goThere(player, event));
    }

    private ItemStack entryTile(AuditEvent event) {
        AuditCategory category = event.action().category();
        Component name = MiniText.mm("<" + category.colour() + ">" + category.symbol() + " "
                + MiniText.escape(sentence(event.action().phrase())));

        Lore lore = new Lore();
        lore.add(Strings.text("audit.audit-menu.entry.who", "name", MiniText.escape(event.actorName()))
                + (event.staff() ? Strings.text("audit.audit-menu.entry.staff-tag") : ""));
        if (event.target() != null) {
            lore.add(Strings.text("audit.audit-menu.entry.what", "value", MiniText.escape(event.target())));
        }
        if (event.detail() != null) {
            lore.addEmpty();
            lore.wrap("<gray>" + MiniText.escape(event.detail()));
        }
        lore.addEmpty();
        Point at = event.position();
        if (at != null) {
            lore.add(Strings.text("audit.audit-menu.entry.where",
                    "x", at.blockX(), "y", at.blockY(), "z", at.blockZ()));
        }
        lore.add(Strings.text("audit.audit-menu.entry.when", "time", TimeFmt.naturalTime(event.at())));
        // Only clickable when there is somewhere to go.
        if (destination(event) != null) {
            lore.addEmpty();
            lore.add(Strings.text("audit.audit-menu.entry.click-hint"));
        }

        return MenuStack.of(event.displayIcon(), name, lore);
    }

    /**
     * null when there is no destination. A recorded position is usually just the actor's feet, so only
     * AuditAction#locatable actions are clickable.
     */
    private static Point destination(AuditEvent event) {
        return event.action().locatable() ? event.position() : null;
    }

    private void goThere(Player player, AuditEvent event) {
        Point at = destination(event);
        if (at == null) {
            // A silent click reads as a broken button, so say what is missing.
            Sounds.fail(player);
            Msg.cant(player, Strings.text("audit.audit-menu.no-destination"));
            return;
        }
        player.closeInventory();
        player.teleport(new net.minestom.server.coordinate.Pos(
                at.blockX() + 0.5, at.blockY(), at.blockZ() + 0.5));
        Sounds.success(player);
    }

    private ItemStack backTile() {
        return MenuStack.of(Material.ARROW, MiniText.mm(Strings.text("audit.audit-menu.back")), new Lore());
    }

    /**
     * Colour is the whole selection signal (grey when inactive, the option's own colour when active),
     * hence no framework bullet.
     */
    private static Component filterLine(String label, boolean selected) {
        Option option = optionFor(label);
        return MiniText.mm("<" + (selected ? option.colour() : "gray") + ">"
                + option.symbol() + " " + label);
    }

    private record Option(String symbol, String colour) {
    }

    private static Option optionFor(String label) {
        for (AuditCategory category : AuditCategory.VALUES) {
            if (category.label().equals(label)) {
                return new Option(category.symbol(), category.colour());
            }
        }
        return new Option(ALL_SYMBOL, ALL_COLOUR);
    }

    private static String sentence(String phrase) {
        if (phrase == null || phrase.isEmpty()) {
            return Strings.text("audit.audit-menu.phrase-fallback");
        }
        return Character.toUpperCase(phrase.charAt(0)) + phrase.substring(1);
    }

    @Override
    public ItemStack renderButton(Player player) {
        Lore lore = new Lore();
        lore.wrap(Strings.text("audit.audit-menu.button.description"));
        lore.addEmpty();
        lore.add(Strings.text("audit.audit-menu.button.entries", "count", AuditLog.size(house)));
        lore.addEmpty();
        lore.add(Strings.text("audit.audit-menu.button.click-hint"));
        return MenuStack.of(Material.BOOKSHELF,
                MiniText.mm("<#8FE3FF>" + ICON + Strings.text("audit.audit-menu.button.title")), lore);
    }

    @Override
    protected MenuGate gate() {
        // Not a Capability (none model "owns this plot"); canManage is the owner-or-admin predicate
        // every other owner gate uses.
        return MenuGate.custom("owner-only: the audit log of the sandbox you are standing in",
                player -> SandboxServices.canManage(player, house));
    }

    private record AuditTile(ItemStack item, Consumer<Player> onClick) implements ChestButton {
        @Override
        public void clickButton(Player player, ButtonClick click) {
            onClick.accept(player);
        }

        @Override
        public ItemStack renderButton(Player player) {
            return item;
        }
    }
}
