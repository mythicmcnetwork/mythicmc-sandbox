package com.mythicmc.sandboxmc.blocktrigger;

import com.mythicmc.sandboxmc.engine.Behaviour;
import net.minestom.server.coordinate.Point;

import java.util.ArrayList;
import java.util.List;

/**
 * Per-block rules. Unbreakable overrides the guest guard (visitors too); regenSeconds 0 means it stays
 * broken, and is ignored when unbreakable.
 */
public final class BlockTrigger {

    public boolean unbreakable = false;
    public int regenSeconds = 0;
    public List<Behaviour> behaviours = new ArrayList<>();

    public static String key(Point pos) {
        return pos.blockX() + ":" + pos.blockY() + ":" + pos.blockZ();
    }

    public boolean isEmpty() {
        return !unbreakable && regenSeconds <= 0 && (behaviours == null || behaviours.isEmpty());
    }
}
