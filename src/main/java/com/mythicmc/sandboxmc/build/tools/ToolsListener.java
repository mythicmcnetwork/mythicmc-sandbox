package com.mythicmc.sandboxmc.build.tools;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.tools.click.ToolClickSide;
import com.mythicmc.sandboxmc.build.tools.click.impl.AirToolClick;
import com.mythicmc.sandboxmc.build.tools.click.impl.BlockToolClick;
import com.mythicmc.sandboxmc.build.tools.click.impl.InventoryToolClick;
import com.mythicmc.sandboxmc.build.tools.generics.NotImplementedTool;
import com.mythicmc.sandboxmc.build.tools.security.ToolSignature;
import net.minestom.server.entity.Player;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.event.player.PlayerBlockBreakEvent;
import net.minestom.server.event.player.PlayerBlockInteractEvent;
import net.minestom.server.event.player.PlayerHandAnimationEvent;
import net.minestom.server.event.player.PlayerUseItemEvent;
import net.minestom.server.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

public final class ToolsListener {
    private static final Logger LOG = LoggerFactory.getLogger(ToolsListener.class);

    private final Map<CreativeToolType, CreativeTool<?, ?>> toolsByType = new EnumMap<>(CreativeToolType.class);

    private final com.mythicmc.sandboxmc.core.gui.support.PlayerTickCooldownMap clickCd =
            new com.mythicmc.sandboxmc.core.gui.support.PlayerTickCooldownMap(2);

    public void register(CreativeTool<?, ?> tool) {
        toolsByType.put(tool.getType(), tool);
    }

    public CreativeTool<?, ?> get(CreativeToolType type) {
        return toolsByType.computeIfAbsent(type, NotImplementedTool::new);
    }

    public Collection<CreativeTool<?, ?>> getAll() {
        return Collections.unmodifiableCollection(toolsByType.values());
    }

    @Nullable
    public CreativeTool<?, ?> get(ItemStack item) {
        String toolDbKey = item.getTag(CreativeTool.TOOL_TYPE_TAG);
        if (toolDbKey == null || !ToolSignature.isValid(item).isValid()) {
            return null;
        }
        CreativeToolType type = CreativeToolType.BY_DBKEY.get(toolDbKey, CreativeToolType.UNKNOWN);
        return type == CreativeToolType.UNKNOWN ? null : get(type);
    }

    public void tickForPlayer(Player player) {
        BuildPlayer buildPlayer = BuildPlayer.of(player);
        CreativeTool<?, ?> toolInHand = get(player.getItemInMainHand());
        if (toolInHand instanceof TickingTool tickingInHand) {
            try {
                tickingInHand.tickHolding(buildPlayer, player.getItemInMainHand());
            } catch (Throwable t) {
                LOG.error("Error ticking held tool " + toolInHand.getType(), t);
            }
        }
        for (CreativeTool<?, ?> tool : toolsByType.values()) {
            if (tool == toolInHand || !(tool instanceof TickingTool tickingTool)) {
                continue;
            }
            try {
                tickingTool.tickWithoutHolding(buildPlayer);
            } catch (Throwable t) {
                LOG.error("Error ticking unheld tool " + tool.getType(), t);
            }
        }
        try {
            buildPlayer.getSnipe().tick();
        } catch (Throwable t) {
            LOG.error("Error ticking snipe preview", t);
        }
        // Without this tick the hand-edit cooldown never flushes.
        buildPlayer.getChangesByHand().tick();
    }

    public void onAnim(PlayerHandAnimationEvent event) {
        Player player = event.getPlayer();
        CreativeTool<?, ?> tool = get(player.getItemInMainHand());
        if (tool == null) {
            return;
        }
        if (!clickCd.get(player).cooldownIfPossible()) {
            return;
        }
        try {
            BuildPlayer bp = BuildPlayer.of(player);
            net.minestom.server.coordinate.Point target = tool.usesQSnipe(bp)
                    ? bp.getSnipe().computeTarget()
                    : com.mythicmc.sandboxmc.build.selection.snap.BlockSelectionUtils.findSelectedBlock(player);
            tool.handleClick(bp, new BlockToolClick(ToolClickSide.LEFT, player.getItemInMainHand(), target, null));
        } catch (Throwable t) {
            LOG.error("Error handling build tool animation", t);
        }
    }

    public void onBreak(PlayerBlockBreakEvent event) {
        CreativeTool<?, ?> tool = get(event.getPlayer().getItemInMainHand());
        if (tool == null) {
            return;
        }
        event.setCancelled(true);
        // A block break is also a left click: reset the cooldown so the swing click does not fire twice.
        clickCd.get(event.getPlayer()).cooldown();
        tool.handleClick(BuildPlayer.of(event.getPlayer()), new BlockToolClick(ToolClickSide.LEFT, event.getPlayer().getItemInMainHand(), event.getBlockPosition().asVec(), null));
    }

    public void onUseAir(PlayerUseItemEvent event) {
        CreativeTool<?, ?> tool = get(event.getItemStack());
        if (tool == null) {
            return;
        }
        event.setCancelled(true);
        if (!clickCd.get(event.getPlayer()).cooldownIfPossible()) {
            return;
        }
        tool.handleClick(BuildPlayer.of(event.getPlayer()), new AirToolClick(ToolClickSide.RIGHT, event.getItemStack()));
    }

    public void onUseOnBlock(PlayerBlockInteractEvent event) {
        CreativeTool<?, ?> tool = get(event.getPlayer().getItemInMainHand());
        if (tool == null) {
            return;
        }
        event.setCancelled(true);
        if (!clickCd.get(event.getPlayer()).cooldownIfPossible()) {
            return;
        }
        tool.handleClick(BuildPlayer.of(event.getPlayer()), new BlockToolClick(ToolClickSide.RIGHT, event.getPlayer().getItemInMainHand(), event.getBlockPosition(), null));
    }

    public void onClickItem(InventoryPreClickEvent event) {
        CreativeTool<?, ?> tool = get(event.getClickedItem());
        if (tool == null) {
            return;
        }
        tool.handleClickInInventory(BuildPlayer.of(event.getPlayer()), new InventoryToolClick(ToolClickSide.LEFT, event.getClickedItem(), event));
    }
}
