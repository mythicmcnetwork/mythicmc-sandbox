package com.mythicmc.sandboxmc.build.commands.tools;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.menu.CreativeMainMenu;
import com.mythicmc.sandboxmc.build.menu.clipboard.ClipboardMenu;
import com.mythicmc.sandboxmc.build.tools.ToolsListener;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.permission.Capability;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.CommandContext;
import org.jetbrains.annotations.NotNull;

public class ClipboardCommand extends Command implements Gated {
    public static final String LABEL = "clipboard";

    public ClipboardCommand() {
        super(LABEL);
        setDefaultExecutor(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                ToolsListener tools = player.getCreative().getToolsListener();

                CreativeMainMenu mainMenu = new CreativeMainMenu(player);
                new ClipboardMenu(mainMenu, tools).display(player.getPlayer());
            }
        });
    }

    @Override
    public MenuGate gate() {
        // Gated like the wand and Build Tools menu, not by Build Mode being open.
        return Gates.of(Capability.WORLDEDIT);
    }
}
