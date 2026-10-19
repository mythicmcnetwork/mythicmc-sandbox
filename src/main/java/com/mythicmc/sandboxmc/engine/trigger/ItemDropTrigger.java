package com.mythicmc.sandboxmc.engine.trigger;

import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.engine.TriggerType;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;

/**
 * A player drops an item inside the region; %var_item% is its material and %var_amount% the count. cancel_event
 * keeps it in their hand.
 */
public final class ItemDropTrigger implements TriggerType {

    public static final String ID = "item_drop";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String displayName() {
        return Strings.text("engine.trigger.item-drop-trigger.display-name");
    }

    @Override
    public Material icon() {
        return Material.DROPPER;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of();
    }
}
