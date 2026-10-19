package com.mythicmc.sandboxmc.build.menu.patterns;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.build.menu.patterns.use.ChoosePatternMenu;
import com.mythicmc.sandboxmc.build.menu.patterns.use.RecursionLimitButton;
import com.mythicmc.sandboxmc.build.menu.util.CreativeConsumer;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.RecursivePattern;
import com.mythicmc.sandboxmc.build.patterns.blocks.PatternBlock;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.build.support.BlockFmt;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.tools.impl.tinker.TinkeredBlock;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.ItemStack;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.Nullable;

import java.util.List;


public class PatternSelectionMenu extends ChestMenu {
    private final ChestMenu parent;
    private final CreativeConsumer<CreativePattern> onSelect;

    private @Nullable CreativePattern parentPattern;
    private @Nullable CreativePattern existing;

    private final MenuList<Block> menuList;

    public PatternSelectionMenu(ChestMenu parent, CreativeConsumer<CreativePattern> onSelect) {
        super(Strings.text("build.menu.patterns.pattern-selection-menu.title"));
        this.parent = parent;
        this.onSelect = onSelect;

        CreativeConsumer<Block> onSelectBlock = (player, block) -> onSelect.accept(player, new SingleBlockPattern(block));;
        this.menuList = new MenuList<>(this, ChestLayouts.INSIDE, block -> new SelectBlockProxy(this, onSelectBlock, block));
        menuList.withSearch(BlockFmt::getName);

        setBreadcrumbs(parent, Strings.text("build.menu.patterns.pattern-selection-menu.breadcrumb-title"), Strings.text("build.menu.patterns.pattern-selection-menu.breadcrumb-subtitle"));
    }

    public PatternSelectionMenu editing(@Nullable CreativePattern existing) {
        this.existing = existing;
        return this;
    }

    public PatternSelectionMenu parent(@Nullable CreativePattern parent) {
        this.parentPattern = parent;
        return this;
    }

    @Override
    protected void registerButtons() {
        List<Block> blocks = BlockSelectionMenu.BLOCK_LIST.get();
        menuList.distribute(blocks, this::reg);

        reg().goBack(parent);
        reg().breadcrumbs();

        reg(size.last() - 1, new SelectionInfoButton());
        reg(size.last() - 7, new SelectAirButton(onSelect).offerPassthrough());

        if (parentPattern instanceof RecursivePattern recursive && recursive.hasReachedRecursionLimit()) {
            reg(size().bottomCenter() - 1, new RecursionLimitButton());
        } else {
            reg(size().bottomCenter() - 1, new ChoosePatternMenu(this, onSelect).editing(existing));
        }
    }

    @Override
    public void handleClickPlayerInventoryWhileOpen(InventoryPreClickEvent event) {
        event.setCancelled(true);
        BuildPlayer player = BuildPlayer.of(event.getPlayer());
        CreativePattern pattern = grabPatternFromInventoryClick(event, parentPattern);

        if (pattern != null) {
            onSelect.accept(player, pattern);
        }
    }

    @Nullable
    public static CreativePattern grabPatternFromInventoryClick(InventoryPreClickEvent event, @Nullable CreativePattern parentPattern) {
        BuildPlayer player = BuildPlayer.of(event.getPlayer());

        ItemStack item = event.getClickedItem();
        if (item.isAir()) {
            return null;
        }

        PatternBlock patternBlock = PatternBlock.get(item);
        if (patternBlock != null) {
            CreativePattern pattern = patternBlock.pattern().copy();
            if (pattern instanceof RecursivePattern recursive && parentPattern != null) {
                recursive.setParent(parentPattern.copy());
                if (recursive.computeDeepestChildDepth() > RecursivePattern.RECURSION_LIMIT) {
                    player.playSound(SoundEvent.ENTITY_CAT_DEATH, 1.3);
                    player.sendPit(NamedTextColor.RED, Strings.text("build.menu.patterns.pattern-selection-menu.cant-title"),
                            MiniText.mm(Strings.text("build.menu.patterns.pattern-selection-menu.cant-recursion")));
                    return null;
                }
            }
            return pattern.copy();
        }

        Block block = item.material().block();
        if (block == null) {
            player.playSound(SoundEvent.ENTITY_CAT_DEATH, 1.3);
            player.sendPit(NamedTextColor.RED, Strings.text("build.menu.patterns.pattern-selection-menu.not-block-title"),
                    MiniText.mm(Strings.text("build.menu.patterns.pattern-selection-menu.not-block")));
            return null;
        }

        if (player.getCreative().isTool(item)) {
            player.playSound(SoundEvent.ENTITY_CAT_DEATH, 1.3);
            player.sendPit(NamedTextColor.RED, Strings.text("build.menu.patterns.pattern-selection-menu.is-tool-title"),
                    MiniText.mm(Strings.text("build.menu.patterns.pattern-selection-menu.is-tool")));
            return null;
        }

        TinkeredBlock tinkered = TinkeredBlock.get(item);
        if (tinkered != null) {
            block = tinkered.block();
        }

        return new SingleBlockPattern(block);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
