package com.mythicmc.sandboxmc.build.tools.snipe;

import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.entity.Player;

public abstract class ToolSnipe<ItemBound> {
    protected final BuildPlayer player;
    protected final CreativeInstance instance;

    private BlockVec target;

    protected boolean removed = false;

    public ToolSnipe(BuildPlayer player) {
        this.player = player;
        this.instance = player.getInstance();
    }

    public boolean isValid() {
        return player.getInstance() == instance && player.isOnline() && !removed;
    }

    public BlockVec getTarget() {
        return target;
    }

    // Preview entities live in a shared instance: gate them to this viewer alone.
    public Player getOwner() {
        return player.getPlayer();
    }

    public final void tick(BlockVec target, ItemBound settings) {
        this.target = target;
        if (!isValid()) {
            remove();
            return;
        }
        handleTick(target, settings);
    }

    protected abstract void handleTick(BlockVec target, ItemBound settings);

    public final void remove() {
        if (removed) {
            return;
        }
        this.removed = true;
        handleRemove();
    }

    protected abstract void handleRemove();
}
