package com.mythicmc.sandboxmc.build.commands.tools;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.menu.CreativeMainMenu;
import com.mythicmc.sandboxmc.build.menu.tools.ToolsSelectionMenu;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.ToolsListener;
import net.kyori.adventure.text.format.NamedTextColor;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.permission.Capability;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.command.builder.arguments.ArgumentType;
import org.jetbrains.annotations.NotNull;


public class ToolCommand extends Command implements Gated {
    public static final String LABEL = "tool";
    public static final String SHORTHAND = "t";
    public static final String TOOLS_ALT = "tools";

    public ToolCommand() {
        super(LABEL, SHORTHAND, TOOLS_ALT);

        setDefaultExecutor(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                ToolsListener toolsListener = player.getCreative().getToolsListener();

                CreativeMainMenu mainMenu = new CreativeMainMenu(player);
                new ToolsSelectionMenu(player, mainMenu, toolsListener).display(player.getPlayer());
            }
        });

        for (CreativeToolType toolType : CreativeToolType.values()) {
            // Clear, Time and Weather are system placeholders, not spawnable tools.
            if (toolType == CreativeToolType.CLEAR
                    || toolType == CreativeToolType.TIME
                    || toolType == CreativeToolType.WEATHER
                    || (toolType == CreativeToolType.PATH && !toolType.canInstantiate())) {
                continue;
            }
            addSyntax(new CreativeExecutor() {
                @Override
                public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                    boolean canEdit = player.canEditWorld();

                    ToolsListener toolsListener = player.getCreative().getToolsListener();
                    if (!toolType.canInstantiate()) {
                        player.sendPit(NamedTextColor.RED, Strings.text("build.commands.tools.tool-command.cant.title"), MiniText.mm(Strings.text("build.commands.tools.tool-command.cant-spawn.message")));
                        return;
                    }

                    if (!canEdit && !toolType.isAvailableWithoutBuildPerms()) {
                        player.sendPit(NamedTextColor.RED, Strings.text("build.commands.tools.tool-command.cant.title"), MiniText.mm(Strings.text("build.commands.tools.tool-command.no-perms.message")));
                        return;
                    }

                    CreativeTool tool = toolsListener.get(toolType);
                    tool.giveToPlayer(player);
                }

                @Override
                public boolean canRunWithoutBuildPermissions(BuildPlayer player) {
                    return true;
                }
            }, ArgumentType.Literal(toolType.getDbKey()));
        }
    }

    @Override
    public MenuGate gate() {
        // Gated like the wand and Build Tools menu, not by Build Mode being open.
        return Gates.of(Capability.WORLDEDIT);
    }
}
