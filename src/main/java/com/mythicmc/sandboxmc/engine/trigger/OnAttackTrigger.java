package com.mythicmc.sandboxmc.engine.trigger;

import com.mythicmc.sandboxmc.engine.TriggerType;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

/** The NPC takes no damage; this is purely a hit signal. The attacker is the context player. */
public final class OnAttackTrigger implements TriggerType {

    public static final String ID = "on_attack";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String displayName() {
        return Strings.text("engine.trigger.on-attack-trigger.display-name");
    }

    @Override
    public Material icon() {
        return Material.fromKey("minecraft:iron_sword");
    }
}
