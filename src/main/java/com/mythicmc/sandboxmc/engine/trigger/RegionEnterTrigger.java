package com.mythicmc.sandboxmc.engine.trigger;

import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.engine.TriggerType;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;

/** Fires once on crossing in; the region name rides the context as "region". */
public final class RegionEnterTrigger implements TriggerType {

    public static final String ID = "region_enter";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String displayName() {
        return Strings.text("engine.trigger.region-enter-trigger.display-name");
    }

    @Override
    public Material icon() {
        return Material.OAK_DOOR;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of();
    }
}
