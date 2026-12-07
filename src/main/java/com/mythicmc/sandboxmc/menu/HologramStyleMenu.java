package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.hologram.Hologram;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.metadata.display.AbstractDisplayMeta.BillboardConstraints;
import net.minestom.server.entity.metadata.display.TextDisplayMeta;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** Every change writes through to the live entity and is read back off it, so there is no draft state. */
final class HologramStyleMenu extends ChestMenu {

    private static final String K = "menu.hologram-style-menu.";

    private final Hologram hologram;
    private final String backLabel;
    private final Consumer<Player> back;

    HologramStyleMenu(Hologram hologram, String backLabel, Consumer<Player> back) {
        super(Strings.text(K + "title"), ChestSize.FOUR);
        this.hologram = hologram;
        this.backLabel = backLabel;
        this.back = back;
    }

    void open(Player player) {
        display(player);
    }

    private void reopen(Player player) {
        new HologramStyleMenu(hologram, backLabel, back).open(player);
    }

    @Override
    protected void registerButtons() {
        int panel = hologram.backgroundOpacity();
        int text = hologram.textOpacity();
        BillboardConstraints billboard = hologram.billboard();
        // Gated like this menu, not the colour editor's staff-only default, or owners get "You can't open that here".
        reg(10, TileButton.any(tile(Material.PURPLE_STAINED_GLASS, "background-color", "click-to-pick-colour",
                        Strings.text(K + "current-simple", "value", String.format("#%06X", hologram.backgroundColor() & 0xFFFFFF))),
                player -> new ColorEditorMenu(Strings.text(K + "panel-colour-label"), hologram::backgroundColor,
                        hologram::backgroundColor, () -> reopen(player), Gates.of(Capability.DECOR)).open(player)));
        reg(11, TileButton.any(tile(Material.GLASS, "background-opacity", "click-to-type-value",
                        Strings.text(K + "current-with-percent", "value", panel, "percent", percent(panel)),
                        Strings.text(K + "background-opacity.hint")),
                player -> promptOpacity(player, "panel-opacity-label", hologram.backgroundOpacity(), hologram::backgroundOpacity)));
        reg(12, TileButton.any(tile(Material.COMPASS, "billboard", "click-to-cycle",
                        Strings.text(K + "current-simple", "value", label(billboard)),
                        "<dark_gray>" + Strings.text(K + "billboard." + billboard.name().toLowerCase(Locale.ROOT))),
                player -> {
                    hologram.billboard(next(BillboardConstraints.values(), hologram.billboard()));
                    changed(player, Msg.SUCCESS, "billboard", "value", label(hologram.billboard()));
                }));
        reg(13, TileButton.any(tile(Material.WHITE_DYE, "text-opacity", "click-to-type-value",
                        Strings.text(K + "current-with-percent", "value", text, "percent", percent(text))),
                player -> promptOpacity(player, "text-opacity-label", hologram.textOpacity(), hologram::textOpacity)));
        reg(14, TileButton.any(tile(Material.PAPER, "alignment", "click-to-cycle",
                        Strings.text(K + "current-simple", "value", label(hologram.alignment()))),
                player -> {
                    hologram.alignment(next(TextDisplayMeta.Alignment.values(), hologram.alignment()));
                    changed(player, Msg.SUCCESS, "alignment", "value", label(hologram.alignment()));
                }));
        boolean seeThrough = hologram.seeThrough();
        reg(15, TileButton.any(tile(seeThrough ? Material.ENDER_EYE : Material.ENDER_PEARL, "see-through",
                        "click-to-toggle", onOff(seeThrough)),
                player -> {
                    hologram.seeThrough(!hologram.seeThrough());
                    toggled(player, hologram.seeThrough(), "see-through");
                }));
        boolean shadow = hologram.textShadow();
        reg(16, TileButton.any(tile(shadow ? Material.BLACK_DYE : Material.LIGHT_GRAY_DYE, "shadow",
                        "click-to-toggle", onOff(shadow)),
                player -> {
                    hologram.textShadow(!hologram.textShadow());
                    toggled(player, hologram.textShadow(), "shadow");
                }));
        reg(size.bottomCenter() - 1, TileButton.any(MenuBar.back(backLabel), back));
        reg(size.bottomCenter(), TileButton.any(MenuBar.close(), Player::closeInventory));
    }

    /** {@code part}'s title and description, then the current value lines and the call to action. */
    private static ItemStack tile(Material material, String part, String ctaKey, String... current) {
        var lore = MenuBar.block(K + part + ".desc", "").add(MenuBar.lines(current)).addEmpty().add(Strings.text(K + ctaKey));
        return MenuBar.tile(material, Strings.text(K + part + ".title"), lore);
    }

    private void changed(Player player, net.kyori.adventure.text.format.TextColor color, String feedback, Object... fills) {
        Sounds.confirm(player);
        Msg.changed(player, color, K + "feedback.subject", K + "feedback." + feedback, fills);
        reopen(player);
    }

    private void toggled(Player player, boolean on, String feedback) {
        changed(player, on ? Msg.SUCCESS : Msg.WARN, feedback + (on ? "-on" : "-off"));
    }

    private void promptOpacity(Player player, String labelKey, int current, IntConsumer set) {
        Editors.promptInt(player, Strings.text(K + labelKey), current, 0, 255, value -> {
            set.accept(value);
            Msg.changed(player, Msg.SUCCESS, K + "feedback.subject", K + "feedback.opacity",
                    "label", Strings.text(K + labelKey), "value", value, "percent", percent(value));
        }, () -> reopen(player));
    }

    private static <E extends Enum<E>> E next(E[] values, E current) {
        return values[(current.ordinal() + 1) % values.length];
    }

    private static String onOff(boolean on) {
        return Strings.text(K + "current-state", "value", Strings.text(K + (on ? "state.on" : "state.off")));
    }

    private static int percent(int byteValue) {
        return Math.round(byteValue * 100f / 255f);
    }

    private static String label(Enum<?> value) {
        String name = value.name();
        return name.charAt(0) + name.substring(1).toLowerCase(Locale.ROOT);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.DECOR);
    }
}
