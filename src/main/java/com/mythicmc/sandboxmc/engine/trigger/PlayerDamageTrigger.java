package com.mythicmc.sandboxmc.engine.trigger;

/**
 * A player inside the region takes damage, after its properties let the hit through. %var_damage% is the amount,
 * %var_cause% the damage type and %var_attacker% who dealt it (empty for none). cancel_event stops the hit.
 */
public final class PlayerDamageTrigger {

    public static final String ID = "player_damage";

    private PlayerDamageTrigger() {
    }
}
