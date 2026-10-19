package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.builtin.StaticButton;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.function.Consumer;

/**
 * The {@code (String, ItemStack, ...)} constructor takes a prebuilt tile; the {@code (String, Material, String, Lore,
 * ...)} one builds it in house style.
 */
public final class ConfirmMenu extends ChestMenu {

    private static final int SLOT_CONFIRM  = 11;
    private static final int SLOT_QUESTION = 13;
    private static final int SLOT_CANCEL   = 15;

    private final ItemStack question;
    private final Consumer<Player> onConfirm;
    private final Consumer<Player> onCancel;

    private MenuGate gate;

    public ConfirmMenu(String title, ItemStack question, Consumer<Player> onConfirm, Consumer<Player> onCancel) {
        super(titleCase(title), ChestSize.THREE);
        this.question = question;
        this.onConfirm = onConfirm;
        this.onCancel = onCancel;
    }

    public ConfirmMenu(String title, Material icon, String nameMM, Lore lore,
                       Consumer<Player> onConfirm, Consumer<Player> onCancel) {
        this(title, MenuStack.of(icon, MiniText.mm(nameMM), lore), onConfirm, onCancel);
    }

    public void open(Player player) {
        display(player);
    }

    @Override
    protected void registerButtons() {
        reg(SLOT_CONFIRM, new HouseTileButton(MenuStack.of(Material.LIME_WOOL,
                MiniText.mm(Strings.text("menu.confirm-menu.confirm.name")),
                new Lore().add(Strings.text("menu.confirm-menu.confirm.cta"))),
                run(onConfirm)));

        reg(SLOT_QUESTION, new StaticButton(question));

        reg(SLOT_CANCEL, new HouseTileButton(MenuStack.of(Material.RED_WOOL,
                MiniText.mm(Strings.text("menu.confirm-menu.cancel.name")),
                new Lore().add(Strings.text("menu.confirm-menu.cancel.cta"))),
                run(onCancel)));
    }

    private static Consumer<Player> run(Consumer<Player> handler) {
        return handler != null ? handler : Player::closeInventory;
    }

    /**
     * Confirm under a different gate: the default OPEN_MENU asks about the sandbox you stand in, which is wrong for
     * acting on one you own from elsewhere.
     */
    public ConfirmMenu withGate(MenuGate gate) {
        this.gate = gate;
        return this;
    }

    @Override
    protected MenuGate gate() {
        // Resolved here, not in a field initialiser: the super constructor runs first and may consult the gate.
        return gate != null ? gate : Gates.of(Capability.OPEN_MENU);
    }

    private static String titleCase(String title) {
        if (title == null || title.isBlank()) {
            return Strings.text("menu.confirm-menu.default-title");
        }
        StringBuilder out = new StringBuilder(title.length());
        boolean startOfWord = true;
        for (char c : title.toCharArray()) {
            out.append(startOfWord ? Character.toUpperCase(c) : Character.toLowerCase(c));
            startOfWord = !Character.isLetterOrDigit(c);
        }
        return out.toString();
    }
}
