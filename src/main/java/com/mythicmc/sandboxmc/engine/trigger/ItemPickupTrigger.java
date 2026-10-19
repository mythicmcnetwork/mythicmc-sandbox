package com.mythicmc.sandboxmc.engine.trigger;

import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.engine.TriggerType;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;

/**
 * A player picks an item up inside the region; %var_item% is its material and %var_amount% the count.
 * cancel_event leaves it on the ground.
 */
public final class ItemPickupTrigger implements TriggerType {

    public static final String ID = "item_pickup";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String displayName() {
        return Strings.text("engine.trigger.item-pickup-trigger.display-name");
    }

    @Override
    public Material icon() {
        return Material.HOPPER;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of();
    }
}
