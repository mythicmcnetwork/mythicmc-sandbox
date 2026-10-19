package com.mythicmc.sandboxmc.build.tools.snipe;


import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.snipe.settings.SnipePlayerStorage;
import com.mythicmc.sandboxmc.build.tools.snipe.settings.SnipeVisibility;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.item.ItemStack;
import net.minestom.server.sound.SoundEvent;



public class PlayerSnipeHandler {
    private final BuildPlayer player;

    private CreativeTool heldTool;
    private ToolSnipe snipe;

    public PlayerSnipeHandler(BuildPlayer player) {
        this.player = player;
    }

    public double getRange() {
        return player.getCreativeStorage().getSnipe().getRange();
    }

    public BlockVec computeTarget() {
        double range = getRange();
        SnipePlayerStorage storage = player.getCreativeStorage().getSnipe();
        if (storage.isIgnoreBlocks()) {
            return player.getPointInFront(range).asBlockVec();
        } else {
            return player.getTargetBlockPositionOrMax((int) Math.round(range));
        }
    }

    public SnipeVisibility getVisibility() {
        return player.getCreativeStorage().getSnipe().getShapeVisibility();
    }

    public void tick() {
        if (!player.canEditWorld()) {
            remove();
            return;
        }

        ItemStack inHand = player.getItemInMainHand();
        CreativeTool tool = player.getCreative().getToolsListener().get(inHand);

        if (heldTool != tool) {
            this.heldTool = tool;
            if (snipe != null) {
                snipe.remove();
                snipe = null;
            }
            if (tool != null) {
                snipe = tool.createSnipe(player);
            }
        }
        if (snipe == null) {
            return;
        }

        BlockVec target = computeTarget();

        Object itemBound = tool.getItemBound(inHand);
        snipe.tick(target, itemBound);
    }

    public void playRangeSound(double range) {
        double pitch = 0.5 + (range / SnipePlayerStorage.MAX_RANGE) * 1.5;
        player.playSound(SoundEvent.BLOCK_NOTE_BLOCK_FLUTE, pitch);
    }

    public void remove() {
        if (snipe != null) {
            snipe.remove();
        }
    }
}
