package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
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

import java.util.List;
import java.util.function.Consumer;

/** Every change writes through to the live entity and is read back off it, so there is no draft state. */
public final class HologramStyleMenu extends ChestMenu {

    private final Hologram hologram;
    private final Capability capability;
    private final String backLabel;
    private final Consumer<Player> back;

    public HologramStyleMenu(Hologram hologram, Capability capability, String backLabel,
                             Consumer<Player> back) {
        super(Strings.text("menu.hologram-style-menu.title"), ChestSize.FOUR);
        this.hologram = hologram;
        this.capability = capability;
        this.backLabel = backLabel;
        this.back = back;
    }

    public void open(Player player) {
        display(player);
    }

    private void reopen(Player player) {
        new HologramStyleMenu(hologram, capability, backLabel, back).open(player);
    }

    @Override
    protected void registerButtons() {
        // Gated like this menu, not the colour editor's staff-only default, or owners get "You can't open that here".
        reg(10, new DecorTileButton(backgroundColorTile(), player ->
                new ColorEditorMenu(Strings.text("menu.hologram-style-menu.panel-colour-label"), hologram::backgroundColor,
                        rgb -> hologram.backgroundColor(rgb),
                        () -> reopen(player), Gates.of(capability)).open(player)));

        reg(11, new DecorTileButton(backgroundOpacityTile(), player ->
                Editors.promptInt(player, Strings.text("menu.hologram-style-menu.panel-opacity-label"), hologram.backgroundOpacity(), 0, 255,
                        value -> {
                            hologram.backgroundOpacity(value);
                            announceOpacity(player, "menu.hologram-style-menu.panel-opacity-label", value);
                        }, () -> reopen(player))));

        reg(12, new DecorTileButton(billboardTile(), player -> {
            hologram.billboard(next(BillboardConstraints.values(), hologram.billboard()));
            Sounds.confirm(player);
            announce(player, Msg.SUCCESS, "menu.hologram-style-menu.feedback.billboard", "value", label(hologram.billboard()));
            reopen(player);
        }));

        reg(13, new DecorTileButton(textOpacityTile(), player ->
                Editors.promptInt(player, Strings.text("menu.hologram-style-menu.text-opacity-label"), hologram.textOpacity(), 0, 255,
                        value -> {
                            hologram.textOpacity(value);
                            announceOpacity(player, "menu.hologram-style-menu.text-opacity-label", value);
                        }, () -> reopen(player))));

        reg(14, new DecorTileButton(alignmentTile(), player -> {
            hologram.alignment(next(TextDisplayMeta.Alignment.values(), hologram.alignment()));
            Sounds.confirm(player);
            announce(player, Msg.SUCCESS, "menu.hologram-style-menu.feedback.alignment", "value", label(hologram.alignment()));
            reopen(player);
        }));

        reg(15, new DecorTileButton(seeThroughTile(), player -> {
            hologram.seeThrough(!hologram.seeThrough());
            Sounds.confirm(player);
            announceToggle(player, hologram.seeThrough(), "menu.hologram-style-menu.feedback.see-through");
            reopen(player);
        }));

        reg(16, new DecorTileButton(shadowTile(), player -> {
            hologram.textShadow(!hologram.textShadow());
            Sounds.confirm(player);
            announceToggle(player, hologram.textShadow(), "menu.hologram-style-menu.feedback.shadow");
            reopen(player);
        }));

        reg(size.bottomCenter() - 1, new DecorTileButton(
                MenuBar.back(backLabel),
                back::accept));

        reg(size.bottomCenter(), new DecorTileButton(
                MenuBar.close(),
                Player::closeInventory));
    }

    private static void announce(Player player, net.kyori.adventure.text.format.TextColor color, String detailKey,
                                 Object... fills) {
        Msg.changed(player, color, "menu.hologram-style-menu.feedback.subject", detailKey, fills);
    }

    private static void announceToggle(Player player, boolean on, String baseKey) {
        announce(player, on ? Msg.SUCCESS : Msg.WARN, baseKey + (on ? "-on" : "-off"));
    }

    private static void announceOpacity(Player player, String labelKey, int value) {
        announce(player, Msg.SUCCESS, "menu.hologram-style-menu.feedback.opacity",
                "label", Strings.text(labelKey), "value", value, "percent", percent(value));
    }

    private ItemStack backgroundColorTile() {
        List<String> desc = Strings.lines("menu.hologram-style-menu.background-color.desc");
        Lore lore = new Lore()
                .add(desc.get(0))
                .add(desc.get(1))
                .addEmpty()
                .add(Strings.text("menu.hologram-style-menu.current-simple", "value", hex(hologram.backgroundColor())))
                .addEmpty()
                .add(Strings.text("menu.hologram-style-menu.click-to-pick-colour"));
        return MenuStack.of(Material.PURPLE_STAINED_GLASS,
                MiniText.mm(Strings.text("menu.hologram-style-menu.background-color.title")), lore);
    }

    private ItemStack backgroundOpacityTile() {
        int alpha = hologram.backgroundOpacity();
        Lore lore = new Lore()
                .add(Strings.text("menu.hologram-style-menu.background-opacity.desc"))
                .addEmpty()
                .add(Strings.text("menu.hologram-style-menu.current-with-percent",
                        "value", alpha, "percent", percent(alpha)))
                .add(Strings.text("menu.hologram-style-menu.background-opacity.hint"))
                .addEmpty()
                .add(Strings.text("menu.hologram-style-menu.click-to-type-value"));
        return MenuStack.of(Material.GLASS, MiniText.mm(Strings.text("menu.hologram-style-menu.background-opacity.title")), lore);
    }

    private ItemStack billboardTile() {
        BillboardConstraints current = hologram.billboard();
        List<String> desc = Strings.lines("menu.hologram-style-menu.billboard.desc");
        Lore lore = new Lore()
                .add(desc.get(0))
                .add(desc.get(1))
                .addEmpty()
                .add(Strings.text("menu.hologram-style-menu.current-simple", "value", label(current)))
                .add("<dark_gray>" + describe(current))
                .addEmpty()
                .add(Strings.text("menu.hologram-style-menu.click-to-cycle"));
        return MenuStack.of(Material.COMPASS, MiniText.mm(Strings.text("menu.hologram-style-menu.billboard.title")), lore);
    }

    private ItemStack textOpacityTile() {
        int opacity = hologram.textOpacity();
        Lore lore = new Lore()
                .add(Strings.text("menu.hologram-style-menu.text-opacity.desc"))
                .addEmpty()
                .add(Strings.text("menu.hologram-style-menu.current-with-percent",
                        "value", opacity, "percent", percent(opacity)))
                .addEmpty()
                .add(Strings.text("menu.hologram-style-menu.click-to-type-value"));
        return MenuStack.of(Material.WHITE_DYE, MiniText.mm(Strings.text("menu.hologram-style-menu.text-opacity.title")), lore);
    }

    private ItemStack alignmentTile() {
        TextDisplayMeta.Alignment current = hologram.alignment();
        List<String> desc = Strings.lines("menu.hologram-style-menu.alignment.desc");
        Lore lore = new Lore()
                .add(desc.get(0))
                .add(desc.get(1))
                .addEmpty()
                .add(Strings.text("menu.hologram-style-menu.current-simple", "value", label(current)))
                .addEmpty()
                .add(Strings.text("menu.hologram-style-menu.click-to-cycle"));
        return MenuStack.of(Material.PAPER, MiniText.mm(Strings.text("menu.hologram-style-menu.alignment.title")), lore);
    }

    private ItemStack seeThroughTile() {
        boolean on = hologram.seeThrough();
        List<String> desc = Strings.lines("menu.hologram-style-menu.see-through.desc");
        Lore lore = new Lore()
                .add(desc.get(0))
                .add(desc.get(1))
                .addEmpty()
                .add(Strings.text("menu.hologram-style-menu.current-state", "value", onOff(on)))
                .addEmpty()
                .add(Strings.text("menu.hologram-style-menu.click-to-toggle"));
        return MenuStack.of(on ? Material.ENDER_EYE : Material.ENDER_PEARL,
                MiniText.mm(Strings.text("menu.hologram-style-menu.see-through.title")), lore);
    }

    private ItemStack shadowTile() {
        boolean on = hologram.textShadow();
        Lore lore = new Lore()
                .add(Strings.text("menu.hologram-style-menu.shadow.desc"))
                .addEmpty()
                .add(Strings.text("menu.hologram-style-menu.current-state", "value", onOff(on)))
                .addEmpty()
                .add(Strings.text("menu.hologram-style-menu.click-to-toggle"));
        return MenuStack.of(on ? Material.BLACK_DYE : Material.LIGHT_GRAY_DYE,
                MiniText.mm(Strings.text("menu.hologram-style-menu.shadow.title")), lore);
    }

    private static <E extends Enum<E>> E next(E[] values, E current) {
        return values[(current.ordinal() + 1) % values.length];
    }

    private static String onOff(boolean on) {
        return on ? Strings.text("menu.hologram-style-menu.state.on") : Strings.text("menu.hologram-style-menu.state.off");
    }

    private static String hex(int rgb) {
        return String.format("#%06X", rgb & 0xFFFFFF);
    }

    private static int percent(int byteValue) {
        return Math.round(byteValue * 100f / 255f);
    }

    private static String label(Enum<?> value) {
        String name = value.name();
        return name.charAt(0) + name.substring(1).toLowerCase(java.util.Locale.ROOT);
    }

    private static String describe(BillboardConstraints constraints) {
        return switch (constraints) {
            case CENTER -> Strings.text("menu.hologram-style-menu.billboard.center");
            case VERTICAL -> Strings.text("menu.hologram-style-menu.billboard.vertical");
            case HORIZONTAL -> Strings.text("menu.hologram-style-menu.billboard.horizontal");
            case FIXED -> Strings.text("menu.hologram-style-menu.billboard.fixed");
        };
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(capability);
    }
}
