package com.mythicmc.sandboxmc.build.commands.patterns;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.menu.patterns.PatternSelectionProxy;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.permission.Gates;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.inventory.click.Click;
import org.jetbrains.annotations.NotNull;

public class PatternCommand extends Command implements Gated {
    public static final String LABEL = "pattern";
    public static final String LABELS_ALT = "patterns";

    public PatternCommand() {
        super(LABEL, LABELS_ALT);

        setDefaultExecutor(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                new PatternSelectionProxy(player.createMainMenu()).clickButton(player.getPlayer(), new ButtonClick(player.getPlayer(), new Click.Left(-999)));
            }
        });
    }

    @Override
    public MenuGate gate() {
        // Gated like the wand and Build Tools menu, not by Build Mode being open.
        return Gates.of(Capability.WORLDEDIT);
    }
}
