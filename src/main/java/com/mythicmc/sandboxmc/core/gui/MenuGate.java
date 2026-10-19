package com.mythicmc.sandboxmc.core.gui;

import net.minestom.server.entity.Player;

import java.util.function.Predicate;

/**
 * The permission a menu needs before it may open, declared by the menu itself rather than by
 * whatever happened to open it. One reason plus one predicate: {@code why} is what a refusal logs
 * and what makes an opt-out greppable, {@code refusal} is the sentence the player hears, {@code test}
 * is the check.
 *
 * <p>Menus used to be gated by their callers: a command checked a permission and then opened the
 * menu, so the menu was exactly as safe as the least careful route into it. That is a gate you can
 * forget, and on the sandbox it was forgotten repeatedly. {@code /particles}, {@code /sounds} and
 * {@code /placeholders} once opened for a visitor whose Back button then handed them the whole
 * manager. Later, a Build Mode session that outlived its own permission let the Creative Menu open
 * for a player the gates would have refused, because the route in was a tool click that asked
 * {@code isActive} and never asked the permission layer anything.</p>
 *
 * <p>So the gate moved onto the menu. {@link ChestMenu#gate()} is abstract, which means a new menu
 * does not compile until it says who may open it, and it is enforced in {@link ChestMenu#display},
 * the single path every menu opens through. A caller may still check first to give a better message,
 * but forgetting to is no longer a hole.</p>
 *
 * <p>This is deliberately free of any permission model. A caller with a capability system builds
 * its gates from its own factory returning this type; everything here needs is a predicate over a
 * player.</p>
 */
public record MenuGate(String why, String refusal, Predicate<Player> test) {

    /**
     * What a player hears when no gate supplied its own sentence. Deliberately vague, because a gate
     * that has not been given a reason cannot invent one; supply {@code refusal} and say the thing.
     */
    public static final String GENERIC_REFUSAL = "You can't use that here.";

    /** A rule with no capability behind it (staff only, self-scoped with a twist). Say why. */
    public static MenuGate custom(String why, Predicate<Player> test) {
        return new MenuGate(why, GENERIC_REFUSAL, test);
    }

    /**
     * The same, plus the sentence the player hears instead of {@link #GENERIC_REFUSAL}. Prefer this
     * on anything a player will plausibly try: the house style asks a refusal to be "a clear
     * sentence saying what went wrong", and "you can't use that here" is not one. Write the reason,
     * not the rule ("Pulling everyone is a staff action (enable admin mode first).").
     */
    public static MenuGate custom(String why, String refusal, Predicate<Player> test) {
        return new MenuGate(why, refusal, test);
    }

    /**
     * No gate, on purpose: a guest-facing or self-scoped menu. The reason is not optional, so an
     * opt-out has to be argued for and {@code grep -rn "MenuGate.open"} lists every menu a guest can
     * reach, on one screen.
     */
    public static MenuGate open(String why) {
        return new MenuGate(why, GENERIC_REFUSAL, _ -> true);
    }

    /** Whether this player may open the menu right now. A gate that blows up refuses. */
    public boolean allows(Player player) {
        try {
            return player != null && test.test(player);
        } catch (Throwable t) {
            return false;
        }
    }
}
