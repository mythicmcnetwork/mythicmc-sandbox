package com.mythicmc.sandboxmc.engine.preset;

import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

public final class PresetsCommand extends Command implements Gated {

    public PresetsCommand() {
        super("presets", "preset");

        setDefaultExecutor((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("engine.preset.presets-command.players-only"));
                return;
            }
            PresetsMenu.open(player, null);
        });
    }

    @Override
    public MenuGate gate() {
        return MenuGate.open("opens the Presets menu, which gates itself");
    }
}
