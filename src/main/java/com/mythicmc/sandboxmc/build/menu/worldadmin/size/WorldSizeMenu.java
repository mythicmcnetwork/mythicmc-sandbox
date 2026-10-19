package com.mythicmc.sandboxmc.build.menu.worldadmin.size;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.storage.datainworld.CreativeWorldSize;
import com.mythicmc.sandboxmc.build.storage.datainworld.CreativeWorldStorage;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;


public class WorldSizeMenu extends ChestMenu {
    public static final String ICON = "\uD83D\uDCCF"; // 📏

    private final ChestMenu parent;

    public WorldSizeMenu(ChestMenu parent) {
        super(Strings.text("build.menu.worldadmin.size.world-size-menu.title"), ChestSize.FOUR);
        this.parent = parent;
    }

    @Override
    protected void registerButtons() {
        int[] layout = { 11, 12, 14, 15 };
        CreativeWorldSize[] sizes = CreativeWorldSize.values();

        for (int i = 0; i < Math.min(layout.length, sizes.length); ++i) {
            reg(layout[i], new WorldSizeButton(parent, sizes[i]));
        }

        reg().goBack(parent);
    }

    @Override
    public ItemStack renderButton(Player p) {
        BuildPlayer player = BuildPlayer.of(p);

        Component name = MiniText.mm("<#00FF8C>" + String.valueOf(ICON) + Strings.text("build.menu.worldadmin.size.world-size-menu.button.title"));

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.menu.worldadmin.size.world-size-menu.lore.body"));
        lore.addEmpty();

        CreativeWorldStorage storage = player.getInstance().getWorldStorage();
        CreativeWorldSize worldSize = storage.getWorldSize();
        lore.add(MiniText.mm(Strings.text("build.menu.worldadmin.size.world-size-menu.lore.size", "size", worldSize.getCuteName())));

        int diameter = worldSize.getChunksDiameter();
        lore.add(MiniText.mm(Strings.text("build.menu.worldadmin.size.world-size-menu.lore.chunks", "diameter", diameter)));
        lore.addEmpty();

        lore.add(MiniText.mm(Strings.text("build.menu.worldadmin.size.world-size-menu.lore.click")));

        return MenuStack.of(worldSize.getIcon(), name, lore);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
