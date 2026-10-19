package com.mythicmc.sandboxmc.engine.trigger;

import com.mythicmc.sandboxmc.engine.TriggerType;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

/** A sneaking right-click opens the NPC editor instead. */
public final class OnInteractTrigger implements TriggerType {

    public static final String ID = "on_interact";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String displayName() {
        return Strings.text("engine.trigger.on-interact-trigger.display-name");
    }

    @Override
    public Material icon() {
        return Material.fromKey("minecraft:tripwire_hook");
    }
}
