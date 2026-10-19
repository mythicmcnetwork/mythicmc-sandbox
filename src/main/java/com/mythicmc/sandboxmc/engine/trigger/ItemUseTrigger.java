package com.mythicmc.sandboxmc.engine.trigger;

import com.mythicmc.sandboxmc.engine.TriggerType;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

/** Right-click with a custom item in the main hand; held stack rides the context under "item". */
public final class ItemUseTrigger implements TriggerType {

    public static final String ID = "item_use";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String displayName() {
        return Strings.text("engine.trigger.item-use-trigger.display-name");
    }

    @Override
    public Material icon() {
        return Material.fromKey("minecraft:carrot_on_a_stick");
    }
}
