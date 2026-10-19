package com.mythicmc.sandboxmc.build.mode;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.commands.NightVisionCommand;
import com.mythicmc.sandboxmc.build.commands.WorldBorderCommand;
import com.mythicmc.sandboxmc.build.selection.NoCuboidSelection;
import com.mythicmc.sandboxmc.build.storage.playerdata.CreativePlayerStorage;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.ToolsListener;
import com.mythicmc.sandboxmc.build.ux.sidebar.CreativeSidebar;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.region.RegionBox;
import com.mythicmc.sandboxmc.scoreboard.Board;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.MinecraftServer;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.attribute.Attribute;
import net.minestom.server.instance.Instance;
import net.minestom.server.potion.PotionEffect;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The build tools, always on: anyone with WORLDEDIT in the house they stand in can use them, nothing to enter
 * or exit. The first tick a player can edit somewhere, their build preferences (speeds, night vision, border)
 * apply; losing that right or leaving the world tears down their selection, previews and tool sidebar and
 * puts their own speeds back. Editing (as opposed to playing, for triggers and regions) is that right plus
 * creative gamemode.
 */
public final class BuildMode {
    private static final ToolsListener TOOLS = new ToolsListener();
    // Where each builder's preferences are applied, with the speeds they had before.
    private static final Map<UUID, Working> WORKING = new ConcurrentHashMap<>();
    // Mid-crossing: PlotBoundary clears effects the tick after arrival, so preferences applied sooner are lost.
    private static final Set<UUID> ARRIVING = ConcurrentHashMap.newKeySet();
    // Whose sidebar is the tool sidebar, shown while they hold a build tool.
    private static final Set<UUID> SIDEBAR = ConcurrentHashMap.newKeySet();
    private static HouseManager houses;
    // Null if registerAll ran without a board.
    private static Board board;

    static {
        for (CreativeToolType type : CreativeToolType.values()) {
            CreativeTool<?, ?> tool = type.instantiate();
            if (tool != null) {
                TOOLS.register(tool);
            }
        }
    }

    private BuildMode() {
    }

    /** The sole owner of a player's build selection; the wand path writes its corners through this. */
    public static com.mythicmc.sandboxmc.build.tools.impl.selection.regular.SelectionTool selectionTool() {
        return (com.mythicmc.sandboxmc.build.tools.impl.selection.regular.SelectionTool)
                TOOLS.get(CreativeToolType.SELECTION);
    }

    public static void registerAll(HouseManager houses, Board board) {
        BuildMode.houses = houses;
        BuildMode.board = board;
        com.mythicmc.sandboxmc.command.SandboxCommands.register(MinecraftServer.getCommandManager(), new BuildCommand());
        com.mythicmc.sandboxmc.command.SandboxCommands.register(MinecraftServer.getCommandManager(), new com.mythicmc.sandboxmc.build.commands.tools.ClipboardCommand());
        com.mythicmc.sandboxmc.command.SandboxCommands.register(MinecraftServer.getCommandManager(), new com.mythicmc.sandboxmc.build.menu.blueprints.BlueprintsCommand());
        if (com.mythicmc.sandboxmc.util.Preview.enabled()) try {
            com.mythicmc.sandboxmc.command.SandboxCommands.register(MinecraftServer.getCommandManager(), new com.mythicmc.sandboxmc.build.commands.patterns.PatternCommand());
        } catch (IllegalStateException aliasCollision) {
            // An alias collided with an already-registered command; skip rather than crash the boot.
        }
        try {
            com.mythicmc.sandboxmc.command.SandboxCommands.register(MinecraftServer.getCommandManager(), new com.mythicmc.sandboxmc.build.commands.tools.ToolCommand());
        } catch (IllegalStateException aliasCollision) {
            // An alias collided with an already-registered command; skip rather than crash the boot.
        }
        // Register every tool's createCommands() once, at boot.
        net.minestom.server.command.CommandManager commandManager = MinecraftServer.getCommandManager();
        // The sidebar, history menu and tool lore all point players at these.
        commandManager.register(new com.mythicmc.sandboxmc.build.commands.history.UndoCommand());
        commandManager.register(new com.mythicmc.sandboxmc.build.commands.history.RedoCommand());
        commandManager.register(new com.mythicmc.sandboxmc.build.commands.history.HistoryCommand());
        for (CreativeTool<?, ?> tool : TOOLS.getAll()) {
            for (Command command : tool.createCommands()) {
                // Tools can share a command name, and a duplicate registration throws, so skip taken names.
                if (commandManager.commandExists(command.getName())) {
                    continue;
                }
                try {
                    commandManager.register(command);
                } catch (IllegalStateException alreadyRegistered) {
                    // An alias of this command collides with an existing one, skip it rather than crash.
                }
            }
        }
        BuildToolListeners.register();
    }

    /** May use the build tools here: WORLDEDIT in the house they stand in. */
    public static boolean canEdit(Player player) {
        if (player == null || houses == null) {
            return false;
        }
        Instance instance = player.getInstance();
        return instance != null && houses.byInstance(instance) != null && Access.can(player, Capability.WORLDEDIT);
    }

    /** Building rather than playing: block and region triggers ignore these edits. */
    public static boolean isEditing(Player player) {
        return player != null && player.getGameMode() == GameMode.CREATIVE && canEdit(player);
    }

    public static ToolsListener tools() {
        return TOOLS;
    }

    public static RegionBox selectionBox(Player player, net.minestom.server.instance.Instance instance) {
        if (player == null || instance == null || player.getInstance() != instance) {
            return null;
        }
        if (!(BuildPlayer.of(player).getSelection() instanceof com.mythicmc.sandboxmc.build.selection.TwoCuboidSelection selection)) {
            return null;
        }
        if (selection.mask() != null) return null;
        return RegionBox.of(
                selection.getPos1().asBlockVec(),
                selection.getPos2().asBlockVec());
    }

    /** The selection's first corner, set even before the second one is, or null without one in this instance. */
    public static net.minestom.server.coordinate.BlockVec selectionPos1(Player player,
                                                                         net.minestom.server.instance.Instance instance) {
        if (player == null || instance == null || player.getInstance() != instance) {
            return null;
        }
        return switch (BuildPlayer.of(player).getSelection()) {
            case com.mythicmc.sandboxmc.build.selection.TwoCuboidSelection two -> two.getPos1().asBlockVec();
            case com.mythicmc.sandboxmc.build.selection.OneCuboidSelection one -> one.getPos1().asBlockVec();
            case null, default -> null;
        };
    }

    /** Opens the Build Tools menu, where the player may edit. */
    public static void openHub(Player player) {
        if (!canEdit(player)) {
            player.sendMessage(MiniText.mm(Strings.text("build.mode.build-mode.own-sandbox-only")));
            return;
        }
        new com.mythicmc.sandboxmc.build.menu.CreativeMainMenu(BuildPlayer.of(player)).display(player);
    }

    /** Per tick: follows the player's edit right, then ticks their tools and tool sidebar. */
    static void tick(Player player) {
        if (!canEdit(player)) {
            leave(player);
            return;
        }
        if (ARRIVING.contains(player.getUuid())) {
            return;
        }
        Working working = WORKING.get(player.getUuid());
        if (working == null || working.instance() != player.getInstance()) {
            leave(player);
            start(player);
        }
        TOOLS.tickForPlayer(player);
        if (board == null) {
            return;
        }
        boolean holding = TOOLS.get(player.getItemInMainHand()) != null;
        if (holding && SIDEBAR.add(player.getUuid())) {
            board.setOverride(player, new CreativeSidebar(BuildPlayer.of(player))::render);
        } else if (!holding && SIDEBAR.remove(player.getUuid())) {
            board.clearOverride(player);
        }
        if (holding) {
            board.refresh(player);
        }
    }

    static void onInstanceChange(Player player) {
        leave(player);
        UUID id = player.getUuid();
        ARRIVING.add(id);
        // Two ticks: lands after PlotBoundary's crossing whichever listener registered first.
        player.scheduler().scheduleNextTick(() -> player.scheduler().scheduleNextTick(() -> ARRIVING.remove(id)));
    }

    static void disconnect(Player player) {
        leave(player);
        ARRIVING.remove(player.getUuid());
    }

    private static void start(Player player) {
        BuildPlayer buildPlayer = BuildPlayer.of(player);
        CreativePlayerStorage prefs = buildPlayer.getCreativeStorage();
        WORKING.put(player.getUuid(), new Working(player.getInstance(), player.getFlyingSpeed(),
                player.getAttribute(Attribute.MOVEMENT_SPEED).getBaseValue()));
        player.setFlyingSpeed(prefs.getFlySpeed());
        // Only add effects the player switched on, so a house's own on_join speed or night vision stays.
        if (prefs.getSpeedEnchant() >= 0) {
            buildPlayer.applyWalkSpeedFromStorage();
        } else {
            player.getAttribute(Attribute.MOVEMENT_SPEED).setBaseValue(prefs.getWalkSpeed());
        }
        if (prefs.hasNightVision()) {
            NightVisionCommand.applyNightVision(buildPlayer);
        }
        WorldBorderCommand.applyWorldBorder(buildPlayer);
    }

    /** Ends the player's build state: selection, previews and tool sidebar go, their own speeds come back. */
    public static void leave(Player player) {
        if (SIDEBAR.remove(player.getUuid()) && board != null) {
            board.clearOverride(player);
        }
        Working working = WORKING.remove(player.getUuid());
        if (working == null) {
            return;
        }
        // The tools stop ticking for this player, so remove the world-render previews or they stay spawned.
        BuildPlayer buildPlayer = BuildPlayer.of(player);
        buildPlayer.getSnipe().remove();
        buildPlayer.getSelection().remove();
        buildPlayer.setSelection(new NoCuboidSelection(buildPlayer));
        buildPlayer.despawnAttachedEntities();

        CreativePlayerStorage prefs = buildPlayer.getCreativeStorage();
        player.setFlyingSpeed(working.flyingSpeed());
        player.getAttribute(Attribute.MOVEMENT_SPEED).setBaseValue(working.walkSpeedBase());
        if (prefs.hasNightVision()) {
            player.removeEffect(PotionEffect.NIGHT_VISION);
        }
        if (prefs.getSpeedEnchant() >= 0) {
            player.removeEffect(PotionEffect.SPEED);
        }
        // A preference may have hidden the client border; outside the tools the real one applies.
        if (player.getInstance() != null) {
            buildPlayer.sendWorldBorder(player.getInstance().getWorldBorder());
        }
    }

    private record Working(Instance instance, float flyingSpeed, double walkSpeedBase) {
    }

    private static final class BuildCommand extends Command
            implements com.mythicmc.sandboxmc.permission.Gated {

        @Override
        public com.mythicmc.sandboxmc.core.gui.MenuGate gate() {
            return com.mythicmc.sandboxmc.permission.Gates.of(Capability.WORLDEDIT);
        }

        private BuildCommand() {
            super("build");
            net.minestom.server.command.builder.CommandExecutor open = (sender, ctx) -> {
                if (sender instanceof Player player) {
                    BuildMode.openHub(player);
                } else {
                    sender.sendMessage(MiniText.mm(Strings.text("build.mode.build-mode.players-only")));
                }
            };
            setDefaultExecutor(open);
            // Old habits like /build on and /build off open the menu too.
            addSyntax(open, net.minestom.server.command.builder.arguments.ArgumentType.StringArray("ignored"));
        }
    }
}
