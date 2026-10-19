package com.mythicmc.sandboxmc.permission;

import com.mythicmc.sandboxmc.core.gui.MenuGate;

/**
 * Turns a {@link Capability} into the {@link MenuGate} a menu declares ({@code MenuGate} lives in core and knows nothing of capabilities).
 */
public final class Gates {

    private Gates() {
    }

    public static MenuGate of(Capability capability) {
        return of(capability, capability.refusal());
    }

    /**
     * With a refusal more specific than {@link Capability#refusal}, for when the capability is broader than the command (/setspawn is gated on BUILD).
     */
    public static MenuGate of(Capability capability, String refusal) {
        return new MenuGate(capability.node(), refusal, player -> Access.can(player, capability));
    }
}
