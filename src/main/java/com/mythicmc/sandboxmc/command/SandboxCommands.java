package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.audit.SelfAudited;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Msg;
import net.minestom.server.command.CommandManager;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Commands register only as {@code C extends Command & Gated}, so a command without a gate fails to
 * compile in Main. The gate is applied as the Minestom condition (which also hides the command from tab
 * completion), and every run and refusal is audited here.
 */
public final class SandboxCommands {

    private static final Logger LOGGER = LoggerFactory.getLogger(SandboxCommands.class);

    private SandboxCommands() {
    }

    public static <C extends Command & Gated> void register(CommandManager manager, C command) {
        MenuGate gate = command.gate();
        command.setCondition((sender, commandString) -> {
            if (!(sender instanceof Player player)) {
                return true;
            }
            if (gate.allows(player)) {
                // A null command string is Minestom asking whether to show the command, not a run; don't audit it.
                if (commandString != null && !(command instanceof SelfAudited)) {
                    AuditLog.record(player, AuditAction.COMMAND_RUN, "/" + command.getName(),
                            argsOf(commandString));
                }
                return true;
            }
            // Null command string is a visibility query; only a real attempt earns a refusal.
            if (commandString != null) {
                Msg.fail(player, "<red>" + gate.refusal());
                AuditLog.record(player, AuditAction.COMMAND_REFUSED, "/" + command.getName(),
                        "Gate: " + gate.why());
                // Logged because a refused gate hides the command, so a wrong gate looks like an unregistered one.
                LOGGER.info("Gate '{}' refused /{} for {}", gate.why(), command.getName(), player.getUsername());
            }
            return false;
        });
        manager.register(command);
        LOGGER.debug("Registered /{} behind gate '{}'", command.getName(), gate.why());
    }

    private static String argsOf(String commandString) {
        int space = commandString.indexOf(' ');
        if (space < 0 || space + 1 >= commandString.length()) {
            return null;
        }
        return commandString.substring(space + 1).strip();
    }
}
