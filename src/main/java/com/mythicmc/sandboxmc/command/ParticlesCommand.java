package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.particle.ParticlesMenu;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

public final class ParticlesCommand extends Command implements Gated {

    public ParticlesCommand() {
        super("particles", "cosmetics", "trails");

        setDefaultExecutor((sender, ctx) -> {
            if (sender instanceof Player player) {
                ParticlesMenu.openFor(player);
            } else {
                Msg.cant(sender, Strings.text("command.particles-command.player-only"));
            }
        });
    }

    @Override
    public MenuGate gate() {
        return MenuGate.open("opens the Particles menu, which gates itself");
    }
}
