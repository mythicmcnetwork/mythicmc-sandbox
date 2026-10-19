package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.npc.Npc;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.List;
import java.util.Map;

public final class GlowColorMenu extends ChestMenu {

    // Near-duplicate hues share a wool; the swatch name, coloured in the exact hue, tells them apart.
    private static final Map<NamedTextColor, String> WOOL = Map.ofEntries(
            Map.entry(NamedTextColor.BLACK, "black"),
            Map.entry(NamedTextColor.DARK_BLUE, "blue"),
            Map.entry(NamedTextColor.DARK_GREEN, "green"),
            Map.entry(NamedTextColor.DARK_AQUA, "cyan"),
            Map.entry(NamedTextColor.DARK_RED, "red"),
            Map.entry(NamedTextColor.DARK_PURPLE, "purple"),
            Map.entry(NamedTextColor.GOLD, "orange"),
            Map.entry(NamedTextColor.GRAY, "light_gray"),
            Map.entry(NamedTextColor.DARK_GRAY, "gray"),
            Map.entry(NamedTextColor.BLUE, "light_blue"),
            Map.entry(NamedTextColor.GREEN, "lime"),
            Map.entry(NamedTextColor.AQUA, "cyan"),
            Map.entry(NamedTextColor.RED, "red"),
            Map.entry(NamedTextColor.LIGHT_PURPLE, "magenta"),
            Map.entry(NamedTextColor.YELLOW, "yellow"),
            Map.entry(NamedTextColor.WHITE, "white"));

    private static final List<NamedTextColor> COLORS = List.of(
            NamedTextColor.BLACK, NamedTextColor.DARK_BLUE, NamedTextColor.DARK_GREEN,
            NamedTextColor.DARK_AQUA, NamedTextColor.DARK_RED, NamedTextColor.DARK_PURPLE,
            NamedTextColor.GOLD, NamedTextColor.GRAY, NamedTextColor.DARK_GRAY,
            NamedTextColor.BLUE, NamedTextColor.GREEN, NamedTextColor.AQUA,
            NamedTextColor.RED, NamedTextColor.LIGHT_PURPLE, NamedTextColor.YELLOW,
            NamedTextColor.WHITE);

    private final Npc npc;

    public GlowColorMenu(Npc npc) {
        super(Strings.text("menu.glow-color-menu.title"));
        this.npc = npc;
        setTitleFunction(p -> MiniText.mm(Strings.text("menu.glow-color-menu.title")));
    }

    public void open(Player player) {
        display(player);
    }

    @Override
    protected void registerButtons() {
        ChestLayouts.INSIDE.distribute(COLORS, (slot, color) -> {
            boolean selected = color.equals(npc.glowColor());
            reg(slot, new TileButton(swatch(color, selected), player -> {
                npc.glowColor(color);
                npc.glow(true);
                Sounds.confirm(player);
                Msg.changed(player, Msg.SUCCESS, "menu.glow-color-menu.feedback.subject",
                        "menu.glow-color-menu.feedback.color", "color", named(color));
                reload().display(player);
            }));
        });

        reg(size.bottomCenter() - 1, new TileButton(backTile(), player -> new NpcEditMenu(npc).open(player)));
        reg(size.bottomCenter(), new TileButton(closeTile(), Player::closeInventory));
        reg(size.bottomCenter() + 1, new TileButton(glowingTile(), this::toggleGlowing));
    }

    private ItemStack glowingTile() {
        boolean on = npc.glow();
        Lore lore = new Lore();
        lore.wrap(Strings.text("menu.glow-color-menu.glowing.desc"));
        lore.addEmpty();
        lore.add(on ? Strings.text("menu.glow-color-menu.glowing.state-on")
                : Strings.text("menu.glow-color-menu.glowing.state-off"));
        lore.addEmpty();
        lore.add(Strings.text("menu.glow-color-menu.click-to-toggle"));
        var builder = MenuStack.of(Material.GLOW_INK_SAC).hideFlags()
                .name(MiniText.mm(Strings.text("menu.glow-color-menu.glowing.title"))).lore(lore);
        if (on) {
            builder.glowing();
        }
        return builder.build();
    }

    private void toggleGlowing(Player player) {
        npc.glow(!npc.glow());
        Sounds.success(player);
        Msg.changed(player, npc.glow() ? Msg.SUCCESS : Msg.WARN, "menu.glow-color-menu.feedback.subject",
                npc.glow() ? "menu.glow-color-menu.feedback.on" : "menu.glow-color-menu.feedback.off");
        reload().display(player);
    }

    private ItemStack swatch(NamedTextColor color, boolean selected) {
        Component name = MiniText.mm(named(color));
        Lore lore = new Lore();
        if (selected) {
            lore.add(Strings.text("menu.glow-color-menu.swatch.current"));
        } else {
            lore.add(Strings.text("menu.glow-color-menu.swatch.click-to-select"));
        }
        var builder = MenuStack.of(material(color)).hideFlags().name(name).lore(lore);
        if (selected) {
            builder.glowing();
        }
        return builder.build();
    }

    private ItemStack backTile() {
        Component name = MiniText.mm(Strings.text("menu.glow-color-menu.back"));
        return MenuStack.of(Material.ARROW, name, new Lore());
    }

    private ItemStack closeTile() {
        Component name = MiniText.mm(Strings.text("menu.glow-color-menu.close"));
        return MenuStack.of(Material.BARRIER, name, new Lore());
    }

    /**
     * Black text on the near-black tooltip is invisible, so the label alone uses dark grey; the outline stays true
     * black.
     */
    private static final String BLACK_LABEL_HEX = "#5C5C5C";

    /**
     * The name in its own hue as MiniMessage; a bare {@link #hex} in front of a label is not a tag and renders
     * literally.
     */
    public static String named(NamedTextColor color) {
        return "<" + hex(color) + ">" + label(color);
    }

    public static String hex(NamedTextColor color) {
        if (NamedTextColor.BLACK.equals(color)) {
            return BLACK_LABEL_HEX;
        }
        return String.format("#%06X", color.value());
    }

    public static String label(NamedTextColor color) {
        return titleCase(NamedTextColor.NAMES.key(color).replace('_', ' '));
    }

    private static String titleCase(String text) {
        StringBuilder out = new StringBuilder();
        for (String word : text.split(" ")) {
            if (word.isEmpty()) {
                continue;
            }
            if (out.length() > 0) {
                out.append(' ');
            }
            out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return out.toString();
    }

    public static Material material(NamedTextColor color) {
        return Material.fromKey("minecraft:" + WOOL.getOrDefault(color, "white") + "_wool");
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.NPCS);
    }
}
