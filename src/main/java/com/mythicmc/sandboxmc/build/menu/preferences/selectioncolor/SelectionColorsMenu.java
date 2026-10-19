package com.mythicmc.sandboxmc.build.menu.preferences.selectioncolor;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.storage.playerdata.SelectionColors;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

public class SelectionColorsMenu extends ChestMenu {
    public static final String ICON = "⃣";

    private final ChestMenu parent;

    public SelectionColorsMenu(ChestMenu parent) {
        super(Strings.text("build.menu.preferences.selectioncolor.selection-colors-menu.title"), ChestSize.FOUR);
        this.parent = parent;
    }

    @Override
    protected void registerButtons() {
        reg(11, new AutoSelectionColor(this));

        reg(13, new FieldSelectionColor(this, Strings.text("build.menu.preferences.selectioncolor.selection-colors-menu.field.no-selection"), Material.RED_NETHER_BRICK_SLAB,
                SelectionColors::getNoSelection, (color, storage) -> storage.setNoSelection(color)));
        reg(14, new FieldSelectionColor(this, Strings.text("build.menu.preferences.selectioncolor.selection-colors-menu.field.one-corner"), Material.RED_NETHER_BRICK_STAIRS,
                SelectionColors::getOneSelection, (color, storage) -> storage.setOneSelection(color)));
        reg(15, new FieldSelectionColor(this, Strings.text("build.menu.preferences.selectioncolor.selection-colors-menu.field.full-selection"), Material.RED_NETHER_BRICKS,
                SelectionColors::getFullSelection, (color, storage) -> storage.setFullSelection(color)));

        reg().goBack(parent);
    }

    @Override
    public ItemStack renderButton(Player p) {
        BuildPlayer player = BuildPlayer.of(p);
        SelectionColors selectionColors = player.getCreativeStorage().getSelectionColors();

        Component name = MiniText.mm("<" + String.valueOf(selectionColors.getFullSelectionHex()) + ">" + String.valueOf(ICON) + Strings.text("build.menu.preferences.selectioncolor.selection-colors-menu.button.title"));

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.menu.preferences.selectioncolor.selection-colors-menu.lore.body"));
        lore.addEmpty();
        lore.add(MiniText.mm(Strings.text("build.menu.preferences.selectioncolor.selection-colors-menu.lore.no", "hex", selectionColors.getNoSelectionHex())));
        lore.add(MiniText.mm(Strings.text("build.menu.preferences.selectioncolor.selection-colors-menu.lore.one", "hex", selectionColors.getOneSelectionHex())));
        lore.add(MiniText.mm(Strings.text("build.menu.preferences.selectioncolor.selection-colors-menu.lore.full", "hex", selectionColors.getFullSelectionHex())));
        lore.addEmpty();
        lore.add(Strings.text("build.menu.preferences.selectioncolor.selection-colors-menu.lore.click"));

        return MenuStack.of(Material.LEAD, name, lore);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
