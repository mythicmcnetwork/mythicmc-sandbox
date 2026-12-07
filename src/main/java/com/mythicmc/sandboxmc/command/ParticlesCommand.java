package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.particle.ParticlesMenu;

public final class ParticlesCommand extends SandboxCommands.PlayerCommand {
    public ParticlesCommand() {
        super(MenuGate.open("opens the Particles menu, which gates itself"), "command.particles-command.player-only", ParticlesMenu::openFor,
                "particles", "cosmetics", "trails");
    }
}
