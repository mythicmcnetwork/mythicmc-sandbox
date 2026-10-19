package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.permission.AdminMode;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sign.SignInput;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.color.Color;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

public final class ColorEditorMenu extends Menu {

    private static final int SWATCH_SLOT = 22;

    private final MenuGate gate;

    private final String title;
    private final IntSupplier get;
    private final IntConsumer set;
    private final Runnable back;

    public ColorEditorMenu(String title, IntSupplier get, IntConsumer set, Runnable back) {
        this(title, get, set, back,
                MenuGate.custom("worldgen authoring is staff only, matching /worlds and /generators",
                        AdminMode::isActive));
    }

    public ColorEditorMenu(String title, IntSupplier get, IntConsumer set, Runnable back, MenuGate gate) {
        super(6, Style.TITLE + Style.smallCaps(title));
        this.title = title;
        this.get = get;
        this.set = set;
        this.back = back;
        this.gate = gate;
        build();
    }

    private void build() {
        int rgb = get.getAsInt() & 0xFFFFFF;
        ItemStack swatch = new ItemBuilder(Material.fromKey("minecraft:leather_chestplate"))
                .name("&f" + Style.smallCaps(title))
                .lore(Style.LORE + Strings.text("menu.color-editor-menu.current", "hex", hex(rgb)),
                        "",
                        Style.CTA + Style.smallCaps(Strings.text("menu.color-editor-menu.click-to-set")))
                .build()
                .with(DataComponents.DYED_COLOR, new Color(rgb));
        setButton(SWATCH_SLOT, swatch, this::promptColor);

        setBack(new ItemBuilder(Material.fromKey("minecraft:arrow"))
                        .name(Style.NAV + Style.smallCaps(Strings.text("menu.color-editor-menu.back"))).build(),
                p -> { Sounds.click(p); back.run(); });
        setClose(new ItemBuilder(Material.fromKey("minecraft:barrier"))
                .name(Style.DESTRUCTIVE + Style.smallCaps(Strings.text("menu.color-editor-menu.close"))).build(), Player::closeInventory);
    }

    private void promptColor(Player player) {
        Sounds.click(player);
        SignInput.open(player, List.of(hex(get.getAsInt() & 0xFFFFFF), "↑ ↑ ↑ ↑ ↑",
                Style.smallCaps(Strings.text("menu.color-editor-menu.hex-colour")), ""), text -> {
            try {
                int parsed = parseHex(text);
                set.accept(parsed);
                Sounds.success(player);
                Msg.changed(player, Msg.SUCCESS, "menu.color-editor-menu.feedback.subject",
                        "menu.color-editor-menu.feedback.set", "label", MiniText.escape(title), "value", hex(parsed));
            } catch (IllegalArgumentException e) {
                Sounds.fail(player);
            }
            // Carry the gate through, or reopening after a typed colour falls back to the staff default.
            new ColorEditorMenu(title, get, set, back, gate).open(player);
        });
    }

    public static String hex(int rgb) {
        return String.format("#%06X", rgb & 0xFFFFFF);
    }

    public static int parseHex(String input) {
        if (input == null) {
            throw new IllegalArgumentException("null hex");
        }
        String hex = input.trim().replace("&", "").replace("#", "");
        if (hex.length() != 6) {
            throw new IllegalArgumentException("expected 6 hex digits: " + input);
        }
        return Integer.parseInt(hex, 16) & 0xFFFFFF;
    }

    @Override
    protected MenuGate gate() {
        return gate;
    }
}
