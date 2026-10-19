package com.mythicmc.sandboxmc.build.commands.tools;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.build.support.PointFmt;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.menu.CreativeMainMenu;
import com.mythicmc.sandboxmc.build.storage.datainworld.waypoints.WaypointStorage;
import com.mythicmc.sandboxmc.build.storage.datainworld.waypoints.WaypointsStorage;
import com.mythicmc.sandboxmc.build.tools.impl.waypoint.menu.WaypointsManagementMenu;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.command.builder.arguments.ArgumentStringArray;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.NotNull;


public class WaypointsCommand extends Command {
    public static final String LABEL = "waypoints";
    public static final String LABEL_SHORT = "wp";

    public WaypointsCommand() {
        super(LABEL, "waypoint", LABEL_SHORT);

        setDefaultExecutor(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                openWaypointsMenu(player);
            }
        });

        ArgumentStringArray nameArg = ArgumentType.StringArray("name");
        nameArg.setSuggestionCallback((sender, context, suggestion) -> {
            if (!(sender instanceof net.minestom.server.entity.Player p)) return;
            BuildPlayer player = BuildPlayer.of(p);
            WaypointsStorage waypoints = player.getInstance().getWorldStorage().getWaypoints();
            String input = suggestion.getInput().toLowerCase().replace("wp ", "").trim();
            waypoints.getList().forEach(waypoint -> {
                String nameLower = waypoint.getName().toLowerCase();
                if (!nameLower.startsWith(input)) return;

                Pos pos = waypoint.getPosition();
                String color = waypoint.getColor().getTextColor().asHexString();
                suggestion.addEntry(new SuggestionEntry(waypoint.getName(), MiniText.mm("<" + String.valueOf(color) + ">" + String.valueOf(PointFmt.fmt10k(pos)))));
            });
        });
        addSyntax(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                WaypointsStorage waypoints = player.getInstance().getWorldStorage().getWaypoints();
                String inputName = String.join(" ", context.get(nameArg));
                WaypointStorage waypoint = waypoints.getByNameIgnoreCase(inputName);
                if (waypoint == null) {
                    player.playSound(SoundEvent.BLOCK_BEACON_DEACTIVATE, 2);
                    player.sendPit(NamedTextColor.RED, Strings.text("build.commands.tools.waypoints-command.not-found.title"), MiniText.mm(Strings.text("build.commands.tools.waypoints-command.not-found.message")));
                    player.sendMessage(MiniText.mm(Strings.text("build.commands.tools.waypoints-command.open-menu.message"))
                            .clickEvent(ClickEvent.runCommand("/" + LABEL))
                            .hoverEvent(MiniText.mm(Strings.text("build.commands.tools.waypoints-command.open-menu.hover"))));
                    return;
                }

                waypoint.openMenu(player);
            }
        }, nameArg);
    }

    public static void openWaypointsMenu(BuildPlayer player) {
        CreativeMainMenu mainMenu = new CreativeMainMenu(player);
        new WaypointsManagementMenu(mainMenu, player).display(player.getPlayer());
    }
}
