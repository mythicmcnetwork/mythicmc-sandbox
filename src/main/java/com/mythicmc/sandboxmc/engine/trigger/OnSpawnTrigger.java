package com.mythicmc.sandboxmc.engine.trigger;

import com.mythicmc.sandboxmc.engine.TriggerType;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

/** No acting player: the context player is null. */
public final class OnSpawnTrigger implements TriggerType {

    public static final String ID = "on_spawn";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String displayName() {
        return Strings.text("engine.trigger.on-spawn-trigger.display-name");
    }

    @Override
    public Material icon() {
        return Material.fromKey("minecraft:firework_rocket");
    }
}
