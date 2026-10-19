package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;

final class SuiteMenu extends ChestMenu {

    private final List<SandboxFeatures.Feature> tiles;

    SuiteMenu(String title, List<SandboxFeatures.Feature> tiles) {
        super(title, ChestSize.SIX);
        this.tiles = tiles;
    }

    void open(Player player) {
        display(player);
    }

    @Override
    protected void registerButtons() {
        int[] slots = spacedSlots(tiles.size());
        for (int i = 0; i < tiles.size() && i < slots.length; i++) {
            SandboxFeatures.Feature tile = tiles.get(i);
            reg(slots[i], new HouseTileButton(SandboxFeatures.tile(tile), tile.opener()));
        }

        reg(size.bottomCenter() - 1, new HouseTileButton(
                MenuStack.of(Material.ARROW, MiniText.mm(Strings.text("menu.suite-menu.back")), new Lore()),
                p -> new HouseManageMenu().open(p)));
        reg(size.bottomCenter(), new HouseTileButton(
                MenuStack.of(Material.BARRIER, MiniText.mm(Strings.text("menu.suite-menu.close")), new Lore()),
                Player::closeInventory));
    }

    static int[] spacedSlots(int n) {
        int[] slots = new int[Math.min(n, 8)];
        int first = Math.min(slots.length, 4);
        for (int i = 0; i < slots.length; i++) {
            boolean top = i < first;
            int inRow = top ? first : slots.length - first;
            int col = top ? i : i - first;
            int start = 13 - (inRow - 1);
            slots[i] = (top ? 9 : 27) + (start - 9) + col * 2;
        }
        return slots;
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.OPEN_MENU);
    }
}
