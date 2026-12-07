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
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.ArgumentWord;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Commands register only as {@code C extends Command & Gated}, so a command without a gate fails to
 * compile in Main. The gate is applied as the Minestom condition (which also hides the command from tab
 * completion), and every run and refusal is audited here.
 */
public final class SandboxCommands {

    private static final Logger LOGGER = LoggerFactory.getLogger(SandboxCommands.class);

    private SandboxCommands() {
    }

    /** A command that runs {@code run} for a player; anyone else gets {@code playerOnlyKey}, or nothing when it is null. */
    public abstract static class PlayerCommand extends Command implements Gated {
        private final MenuGate gate;

        protected PlayerCommand(MenuGate gate, @Nullable String playerOnlyKey, Consumer<Player> run, String name, String... aliases) {
            super(name, aliases);
            this.gate = gate;
            setDefaultExecutor((sender, ctx) -> {
                if (sender instanceof Player player) {
                    run.accept(player);
                } else if (playerOnlyKey != null) {
                    Msg.cant(sender, Strings.text(playerOnlyKey));
                }
            });
        }

        @Override
        public MenuGate gate() {
            return gate;
        }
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

    /** What a house editor opens on its entry: the player, the house they stand in, and the entry. */
    public interface EntryOpener<T> {
        void open(Player player, House house, T entry);
    }

    /**
     * {@code /<name> [id]}: the house's list editor, or the editor of one entry by id, for SCRIPTING holders in the
     * house they stand in. Messages are {@code <keys>.players-only}, {@code .stand-in-sandbox}, {@code .<notOwnKey>}
     * and {@code .not-found}.
     */
    public abstract static class HouseEditorCommand<T> extends PlayerCommand {
        protected HouseEditorCommand(String keys, String notOwnKey, HouseManager houses,
                                     Function<House, Map<String, T>> entries, BiConsumer<Player, House> openList,
                                     EntryOpener<T> openEntry, String name, String... aliases) {
            super(Gates.of(Capability.SCRIPTING), keys + ".players-only", player -> {
                House house = scriptingHouse(houses, player, keys, notOwnKey);
                if (house != null) openList.accept(player, house);
            }, name, aliases);
            ArgumentWord idArg = ArgumentType.Word("id");
            idArg.setSuggestionCallback((sender, ctx, suggestion) -> {
                if (!(sender instanceof Player player)) return;
                House house = houses.byInstance(player.getInstance());
                if (house != null && Access.can(player, Capability.SCRIPTING)) {
                    entries.apply(house).keySet().forEach(id -> suggestion.addEntry(new SuggestionEntry(id)));
                }
            });
            addSyntax((sender, ctx) -> {
                if (!(sender instanceof Player player)) {
                    Msg.cant(sender, Strings.text(keys + ".players-only"));
                    return;
                }
                House house = scriptingHouse(houses, player, keys, notOwnKey);
                if (house == null) return;
                String id = ctx.get(idArg);
                T entry = entries.apply(house).get(id);
                if (entry == null) {
                    Msg.notFound(player, Strings.text(keys + ".not-found", "id", id));
                    return;
                }
                openEntry.open(player, house, entry);
            }, idArg);
        }

        private static House scriptingHouse(HouseManager houses, Player player, String keys, String notOwnKey) {
            House house = houses.byInstance(player.getInstance());
            if (house == null) {
                Msg.cant(player, Strings.text(keys + ".stand-in-sandbox"));
                return null;
            }
            if (!Access.can(player, Capability.SCRIPTING)) {
                Msg.cant(player, Strings.text(keys + "." + notOwnKey));
                return null;
            }
            return house;
        }
    }

    private static String argsOf(String commandString) {
        int space = commandString.indexOf(' ');
        if (space < 0 || space + 1 >= commandString.length()) {
            return null;
        }
        return commandString.substring(space + 1).strip();
    }
}
