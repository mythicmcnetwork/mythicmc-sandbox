package com.mythicmc.sandboxmc.engine.editor;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * One reusable pick-one screen: the caller supplies labels, icons, the pick handler and where Back returns.
 */
public final class PickerMenu<E> extends ChestMenu {

    private final Function<E, String> namer;
    private final Function<E, Material> iconer;
    private final String actionLine;
    private final String backLabel;
    private final BiConsumer<Player, E> onPick;
    private final Consumer<Player> back;

    private final MenuList<E> list;
    private final List<E> items;
    private Function<E, String> describer;
    /** Null until withGate says otherwise (see gate()). */
    private MenuGate gate;

    public PickerMenu(String title, List<E> items, int page, Function<E, String> namer,
                      Function<E, Material> iconer, String actionLine, String backLabel,
                      BiConsumer<Player, E> onPick, Consumer<Player> back) {
        super(titleCase(title));
        this.items = new ArrayList<>(items);
        this.namer = namer;
        this.iconer = iconer;
        this.actionLine = actionLine;
        this.backLabel = backLabel;
        this.onPick = onPick;
        this.back = back;
        this.list = new MenuList<E>(this, ChestLayouts.INSIDE,
                value -> new MenuButton(() -> render(value), (p, c) -> pick(p, value)))
                // Match the words, not the styling: a query like "f5" must not hit a hex colour.
                .withSearch(value -> plain(namer.apply(value)));
    }

    /** A gray blurb per value under the name. */
    public PickerMenu<E> withDescription(Function<E, String> describer) {
        this.describer = describer;
        return this;
    }

    /**
     * The default gate asks Capability.SCRIPTING for the sandbox you are standing in. Override for a picker
     * reached from a menu acting on a sandbox you own from elsewhere, where the default would refuse the
     * picker it sends you to.
     */
    public PickerMenu<E> withGate(MenuGate gate) {
        this.gate = gate;
        return this;
    }

    public void open(Player player) {
        display(player);
    }

    @Override
    protected void registerButtons() {
        list.distribute(new ArrayList<>(items), this::reg);
        reg(size.bottomCenter(), new MenuButton(this::renderBack, (p, c) -> {
            back.accept(p);
        }));
    }

    private ItemStack render(E value) {
        String label = namer.apply(value);
        // A label with its own colour keeps it; painting everything white would lose the category hues.
        Component name = MiniText.mm(label.startsWith("<") ? label : "<white>" + label);
        Lore lore = new Lore();
        if (describer != null) {
            String description = describer.apply(value);
            if (description != null && !description.isBlank()) {
                lore.wrap("<gray>" + description);
                lore.addEmpty();
            }
        }
        lore.add("<cta>" + cap(actionLine) + "!");
        return MenuStack.of(iconer.apply(value), name, lore);
    }

    private ItemStack renderBack() {
        Component name = MiniText.mm("<title>🔙 <gray>" + cap(backLabel));
        return MenuStack.of(Material.ARROW, name, new Lore());
    }

    private void pick(Player player, E value) {
        onPick.accept(player, value);
    }

    /** Callers pass lowercase names; the inventory title is Title Case. */
    private static String titleCase(String title) {
        if (title == null || title.isEmpty()) {
            return title == null ? "" : title;
        }
        StringBuilder out = new StringBuilder(title.length());
        for (String word : title.split(" ")) {
            if (word.isEmpty()) {
                continue;
            }
            if (!out.isEmpty()) {
                out.append(' ');
            }
            // The one acronym in the list.
            out.append(word.equalsIgnoreCase("npc") ? "NPC" : cap(word));
        }
        return out.toString();
    }

    private static String plain(String label) {
        return label == null ? "" : label.replaceAll("<[^<>]*>", "").trim();
    }

    private static String cap(String s) {
        if (s == null || s.isEmpty()) {
            return s == null ? "" : s;
        }
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    @Override
    protected MenuGate gate() {
        // Resolved here, not in a field initialiser: the super constructor runs first and may consult the
        // gate.
        return gate != null ? gate : Gates.of(Capability.SCRIPTING);
    }
}
