package com.mythicmc.sandboxmc.container;

import com.mythicmc.sandboxmc.menu.TileButton;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.menu.CloseButton;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.function.Consumer;

/**
 * The owner's chest settings, opened by right-clicking a container they manage: three mode buttons (see {@link Containers} for what each does) plus Edit Contents.
 */
public final class ChestModeMenu extends ChestMenu {

    private final House house;
    private final String posKey;
    private final Block block;

    public ChestModeMenu(House house, String posKey, Block block) {
        super(Strings.text("container.chest-mode-menu.title"), ChestSize.FOUR);
        this.house = house;
        this.posKey = posKey;
        this.block = block;
    }

    public void open(Player player) {
        display(player);
    }

    @Override
    protected void registerButtons() {
        ChestMode current = house.containers().mode(posKey);

        reg(11, anyClick(modeIcon(Material.RED_STAINED_GLASS, "#F55C5C",
                        Strings.text("container.chest-mode-menu.closed.name"),
                        current == ChestMode.CLOSED,
                        Strings.lines("container.chest-mode-menu.closed.lore").toArray(String[]::new)),
                select(ChestMode.CLOSED)));

        reg(13, anyClick(modeIcon(Material.LIME_WOOL, "#6CDF6C",
                        Strings.text("container.chest-mode-menu.open.name"),
                        current == ChestMode.OPEN,
                        Strings.lines("container.chest-mode-menu.open.lore").toArray(String[]::new)),
                select(ChestMode.OPEN)));

        reg(15, anyClick(modeIcon(Material.MAGENTA_WOOL, "#E069F5",
                        Strings.text("container.chest-mode-menu.replicate.name"),
                        current == ChestMode.REPLICATE,
                        Strings.lines("container.chest-mode-menu.replicate.lore").toArray(String[]::new)),
                select(ChestMode.REPLICATE)));

        Material editIcon = Material.fromKey(block.name());
        Lore editLore = new Lore();
        for (String line : Strings.lines("container.chest-mode-menu.edit-contents.lore")) {
            editLore.add(line);
        }
        reg(size.bottomCenter() - 1, anyClick(
                MenuStack.of(editIcon != null ? editIcon : Material.CHEST,
                        MiniText.mm(Strings.text("container.chest-mode-menu.edit-contents.name")), editLore),
                player -> Containers.openStorage(player, house, posKey, block)));

        reg(size.bottomCenter(), new CloseButton());
    }

    private Consumer<Player> select(ChestMode mode) {
        return player -> {
            house.containers().setMode(posKey, mode);
            AuditLog.record(house, player, AuditAction.CONTAINER_EDITED, posKey,
                    "Mode: " + mode.name().toLowerCase(), player.getPosition(),
                    Material.fromKey(block.name()));
            Msg.changed(player, Msg.SUCCESS, "container.chest-mode-menu.feedback.subject",
                    "container.chest-mode-menu.feedback.mode",
                    "mode", mode.name().charAt(0) + mode.name().substring(1).toLowerCase());
            Sounds.success(player);
            new ChestModeMenu(house, posKey, block).open(player);
        };
    }

    private static ItemStack modeIcon(Material material, String color, String label, boolean selected,
                                      String... description) {
        Lore lore = new Lore();
        for (String line : description) {
            lore.add("<gray>" + line);
        }
        lore.addEmpty();
        lore.add(selected ? Strings.text("container.chest-mode-menu.selected")
                : Strings.text("container.chest-mode-menu.select-prompt"));
        var builder = MenuStack.of(material).hideFlags()
                .name(MiniText.mm("<" + color + "><title>" + label))
                .lore(lore);
        if (selected) {
            builder.glowing();
        }
        return builder.build();
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.CONTAINERS);
    }

    /** A tile that runs {@code action} on any click, left or right. */
    private static TileButton anyClick(ItemStack item, Consumer<Player> action) {
        return new TileButton(item, action, action);
    }
}
