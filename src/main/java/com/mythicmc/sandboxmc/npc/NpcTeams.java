package com.mythicmc.sandboxmc.npc;

import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.MinecraftServer;
import net.minestom.server.color.TeamColor;
import net.minestom.server.network.packet.server.play.TeamsPacket;
import net.minestom.server.scoreboard.Team;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The scoreboard teams backing NPC nametag hiding and glow colour. Glow takes the colour of the entity's team, so there
 * is one shared team per colour plus a colourless one. All hide nametags and disable collisions.
 */
final class NpcTeams {

    private static final Map<NamedTextColor, Team> COLORED = new ConcurrentHashMap<>();
    private static volatile Team noColor;

    private NpcTeams() {
    }

    static Team forColor(NamedTextColor color) {
        if (color == null) {
            return noColorTeam();
        }
        return COLORED.computeIfAbsent(color, c -> {
            String name = NamedTextColor.NAMES.key(c);
            return base("npc_glow_" + name).teamColor(TeamColor.fromName(name)).build();
        });
    }

    private static Team noColorTeam() {
        if (noColor == null) {
            synchronized (NpcTeams.class) {
                if (noColor == null) {
                    noColor = base("npc_no_name").build();
                }
            }
        }
        return noColor;
    }

    private static net.minestom.server.scoreboard.TeamBuilder base(String name) {
        return MinecraftServer.getTeamManager().createBuilder(name)
                .nameTagVisibility(TeamsPacket.NameTagVisibility.NEVER)
                .collisionRule(TeamsPacket.CollisionRule.NEVER);
    }
}
