package com.mythicmc.sandboxmc.engine.trigger;

import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.engine.TriggerType;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;

/**
 * The block's material rides the context under "block". Whether it breaks or regenerates is the
 * BlockTrigger's business.
 */
public final class OnBlockBreakTrigger implements TriggerType {

    public static final String ID = "block_break";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String displayName() {
        return Strings.text("engine.trigger.on-block-break-trigger.display-name");
    }

    @Override
    public Material icon() {
        return Material.DIAMOND_PICKAXE;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of();
    }
}
