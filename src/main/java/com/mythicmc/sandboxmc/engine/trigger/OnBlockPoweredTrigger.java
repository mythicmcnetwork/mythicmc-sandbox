package com.mythicmc.sandboxmc.engine.trigger;

import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.engine.TriggerType;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;

/**
 * A wired block turns on: a button or lever pressed, a plate stepped on, or a redstone signal arriving. The
 * presser is the context player, null when a signal did it. Fired by the redstone tick.
 */
public final class OnBlockPoweredTrigger implements TriggerType {

    public static final String ID = "block_powered";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String displayName() {
        return Strings.text("engine.trigger.on-block-powered-trigger.display-name");
    }

    @Override
    public Material icon() {
        return Material.LEVER;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of();
    }
}
