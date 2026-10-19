package com.mythicmc.sandboxmc.permission;

import com.mythicmc.sandboxmc.core.gui.MenuGate;

/**
 * Declares who may use a piece of player-facing content. Content is registered through a helper whose signature demands a type that is both the content and {@code Gated}, so a missing gate is a compile error at the wiring line (see {@link com.mythicmc.sandboxmc.command.SandboxCommands#register}).
 * {@link MenuGate#open} is a valid answer but needs a reason, and {@code grep -rn "MenuGate.open"} lists every ungated surface.
 */
public interface Gated {

    /** Who may use this. Never null; use {@link MenuGate#open} to say "anyone, because ...". */
    MenuGate gate();
}
