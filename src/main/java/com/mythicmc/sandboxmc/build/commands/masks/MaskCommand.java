package com.mythicmc.sandboxmc.build.commands.masks;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.commands.masks.api.GiveMaskExecutor;
import com.mythicmc.sandboxmc.build.commands.masks.api.MaskItemCommand;
import com.mythicmc.sandboxmc.build.masks.MaskType;
import com.mythicmc.sandboxmc.build.masks.MaskTypes;
import com.mythicmc.sandboxmc.build.menu.CreativeMainMenu;
import com.mythicmc.sandboxmc.build.menu.masks.MasksSelectionMenu;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.command.builder.arguments.ArgumentType;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class MaskCommand extends Command {
    public static final String LABEL = "mask";
    public static final String MASKS_ALT = "masks";
    public static final String ONE_LETTER = "m";

    public MaskCommand() {
        super(LABEL, MASKS_ALT, ONE_LETTER);

        setDefaultExecutor(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                CreativeMainMenu mainMenu = new CreativeMainMenu(player);
                new MasksSelectionMenu(mainMenu).display(player.getPlayer());
            }
        });

        for (MaskType<?> maskType : MaskTypes.getList()) {
            addSyntax(new GiveMaskExecutor(maskType, false), ArgumentType.Literal(maskType.getCommandLabel()));
            addSyntax(new GiveMaskExecutor(maskType, true), ArgumentType.Literal("!" + maskType.getCommandLabel()));

            List<Command> commands = maskType.createCommands();
            commands.forEach(command -> {
                if (command instanceof MaskItemCommand<?>) {
                    addSubcommand(command);
                }
            });
        }
    }
}
