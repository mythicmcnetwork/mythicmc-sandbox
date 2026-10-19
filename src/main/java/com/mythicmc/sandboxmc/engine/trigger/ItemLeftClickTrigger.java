package com.mythicmc.sandboxmc.engine.trigger;

import com.mythicmc.sandboxmc.engine.TriggerType;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

/** Left-click swing with a custom item in the main hand; held stack rides the context under "item". */
public final class ItemLeftClickTrigger implements TriggerType {

    public static final String ID = "item_left_click";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String displayName() {
        return Strings.text("engine.trigger.item-left-click-trigger.display-name");
    }

    @Override
    public Material icon() {
        return Material.fromKey("minecraft:wooden_sword");
    }
}
