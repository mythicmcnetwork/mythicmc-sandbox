package com.mythicmc.sandboxmc.engine.trigger;

/**
 * A player dies inside the region. %var_cause% is the killing damage type and %var_killer% the attacker's name
 * (empty for none). A death cannot be cancelled.
 */
public final class PlayerDeathTrigger {

    public static final String ID = "player_death";

    private PlayerDeathTrigger() {
    }
}
