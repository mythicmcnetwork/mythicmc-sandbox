package com.mythicmc.sandboxmc.build.menu.patterns;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.build.menu.util.CreativeConsumer;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.build.support.BlockFmt;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;


public class BlockSelectionMenu extends ChestMenu {
    private final ChestMenu parent;
    private final CreativeConsumer<Block> onSelect;

    private final MenuList<Block> menuList;

    public BlockSelectionMenu(ChestMenu parent, CreativeConsumer<Block> onSelect) {
        super(Strings.text("build.menu.patterns.block-selection-menu.title"));
        this.parent = parent;
        this.onSelect = onSelect;
        this.menuList = new MenuList<>(this, ChestLayouts.INSIDE, block -> new SelectBlockProxy(this, onSelect, block));
        menuList.withSearch(BlockFmt::getName);

        setBreadcrumbs(parent, Strings.text("build.menu.patterns.block-selection-menu.title"), Strings.text("build.menu.patterns.block-selection-menu.breadcrumb-subtitle"));
    }

    @Override
    protected void registerButtons() {
        List<Block> blocks = BlockSelectionMenu.BLOCK_LIST.get();
        menuList.distribute(blocks, this::reg);

        reg().goBack(parent);
        reg().breadcrumbs();

        reg(size.last() - 1, new SelectionInfoButton());
        reg(size.last() - 7, SelectAirButton.selectBlock(onSelect));
    }

    @Override
    public void handleClickPlayerInventoryWhileOpen(InventoryPreClickEvent event) {
        event.setCancelled(true);

        BuildPlayer player = BuildPlayer.of(event.getPlayer());
        CreativePattern pattern = PatternSelectionMenu.grabPatternFromInventoryClick(event, null);
        if (!(pattern instanceof SingleBlockPattern single)) {
            player.playSound(SoundEvent.ENTITY_CAT_DEATH, 1.3);
            player.sendPit(NamedTextColor.RED, Strings.text("build.menu.patterns.block-selection-menu.cant-title"),
                    MiniText.mm(Strings.text("build.menu.patterns.block-selection-menu.cant")));
            return;
        }

        onSelect.accept(player, single.getBlock());
    }

    private static volatile List<Block> blockListCache;
    public static final Supplier<List<Block>> BLOCK_LIST = () -> {
        List<Block> cached = blockListCache;
        if (cached == null) {
            cached = generateBlocksList();
            blockListCache = cached;
        }
        return cached;
    };
    private static List<Block> generateBlocksList() {
        return Material.values().stream()
                .map(Material::block)
                .filter(Objects::nonNull)
                .toList();
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
