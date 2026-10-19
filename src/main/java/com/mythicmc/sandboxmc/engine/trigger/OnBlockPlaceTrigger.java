package com.mythicmc.sandboxmc.engine.trigger;

import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.engine.TriggerType;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;

/** The placed block's material rides the context under "block". */
public final class OnBlockPlaceTrigger implements TriggerType {

    public static final String ID = "block_place";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String displayName() {
        return Strings.text("engine.trigger.on-block-place-trigger.display-name");
    }

    @Override
    public Material icon() {
        return Material.GRASS_BLOCK;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of();
    }
}
