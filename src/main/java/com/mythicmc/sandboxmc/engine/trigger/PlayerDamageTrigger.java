package com.mythicmc.sandboxmc.engine.trigger;

import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.engine.TriggerType;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;

/**
 * A player inside the region takes damage, after its properties let the hit through. %var_damage% is the amount,
 * %var_cause% the damage type and %var_attacker% who dealt it (empty for none). cancel_event stops the hit.
 */
public final class PlayerDamageTrigger implements TriggerType {

    public static final String ID = "player_damage";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String displayName() {
        return Strings.text("engine.trigger.player-damage-trigger.display-name");
    }

    @Override
    public Material icon() {
        return Material.IRON_CHESTPLATE;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of();
    }
}
