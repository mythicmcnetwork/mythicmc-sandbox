package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.permission.AdminMode;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.worldgen.GeneratorsMenu;
import com.mythicmc.sandboxmc.worldgen.WorldStore;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorStore;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.ArgumentWord;
import net.minestom.server.entity.Player;

public final class GeneratorsCommand extends Command implements Gated {

    public GeneratorsCommand(GeneratorStore generators, WorldStore worlds) {
        super("generators");

        setDefaultExecutor((sender, ctx) -> {
            if (sender instanceof Player player) {
                open(player, generators, worlds);
            }
        });

        ArgumentWord sub = ArgumentType.Word("sub").from("reload");
        addSyntax((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                return;
            }
            if ("reload".equalsIgnoreCase(ctx.get(sub))) {
                if (!staff(player)) {
                    return;
                }
                generators.reload();
                Sounds.success(player);
                Msg.success(player, Strings.text("command.generators-command.reloaded",
                        "count", generators.all().size()));
            } else {
                open(player, generators, worlds);
            }
        }, sub);
    }

    private static void open(Player player, GeneratorStore generators, WorldStore worlds) {
        if (!staff(player)) {
            return;
        }
        GeneratorsMenu.openFor(player, generators, worlds);
    }

    private static boolean staff(Player player) {
        if (!AdminMode.isActive(player.getUuid())) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text("command.generators-command.staff-only"));
            return false;
        }
        return true;
    }

    @Override
    public MenuGate gate() {
        return MenuGate.custom("admin-mode", AdminMode::isActive);
    }
}
