package com.mythicmc.sandboxmc.engine.trigger;

import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.engine.TriggerType;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;

/**
 * A player dies inside the region. %var_cause% is the killing damage type and %var_killer% the attacker's name
 * (empty for none). A death cannot be cancelled.
 */
public final class PlayerDeathTrigger implements TriggerType {

    public static final String ID = "player_death";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String displayName() {
        return Strings.text("engine.trigger.player-death-trigger.display-name");
    }

    @Override
    public Material icon() {
        return Material.SKELETON_SKULL;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of();
    }
}
