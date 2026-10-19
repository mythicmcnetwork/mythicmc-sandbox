package com.mythicmc.sandboxmc.build.commands;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.storage.datainworld.waypoints.WaypointStorage;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.NotNull;


public class RespawnCommand extends Command {
    public static final String LABEL = "respawn";

    public RespawnCommand() {
        super(LABEL);

        setDefaultExecutor(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                CreativeInstance instance = player.getInstance();
                WaypointStorage waypoint = instance.getWorldStorage().getWaypoints().getWorldSpawn();
                if (waypoint == null) {
                    Pos worldSpawn = instance.getWorldSpawn();
                    player.teleport(worldSpawn);

                    player.msg().send(MsgCat.POSITION, NamedTextColor.DARK_PURPLE,
                            Strings.text("build.commands.respawn-command.title"),
                            MiniText.mm(Strings.text("build.commands.respawn-command.default-message")));
                } else {
                    Pos worldSpawn = waypoint.getPosition();
                    player.teleport(worldSpawn);

                    player.msg().send(MsgCat.POSITION, NamedTextColor.DARK_PURPLE,
                            Strings.text("build.commands.respawn-command.title"),
                            MiniText.mm(Strings.text("build.commands.respawn-command.waypoint-message",
                                    "name", String.valueOf(waypoint.getNameMM()))));
                }
                player.playSound(SoundEvent.ENTITY_ENDERMAN_TELEPORT, Pitch.rng(0.5, 0.24));
            }
        });
    }
}
