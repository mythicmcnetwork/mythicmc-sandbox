package com.mythicmc.sandboxmc.tab;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.placeholder.Placeholders;
import com.mythicmc.sandboxmc.core.text.Text;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.MemberRole;
import com.mythicmc.sandboxmc.permission.Relationship;
import com.mythicmc.sandboxmc.ux.VisualIdentity;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;


/**
 * Tab list: each entry shows a globe coloured by what that player is to the sandbox they stand in and their username, with a themed header/footer.
 */
public final class TabList {

    private static final String VISITOR_GLOBE = "#9DFF26";
    private static final String NEUTRAL_GLOBE = "#9AA0A6";

    public void add(Player player) {
        applyName(player);
        applyHeaderFooter(player);
    }

    public void refresh(Player player) {
        applyName(player);
        applyHeaderFooter(player);
    }

    public void refreshHeaderFooterAll() {
        for (Player player : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
            refreshHeaderFooter(player);
        }
    }

    public void refreshHeaderFooter(Player player) {
        applyHeaderFooter(player);
    }

    private void applyName(Player player) {
        player.setDisplayName(Component.text()
                .append(Text.color(globeColor(player) + "🌎"))
                .append(Component.space())
                .append(Component.text(player.getUsername(), NamedTextColor.GRAY))
                .build());
    }

    /**
     * The globe says what this player is to the sandbox they stand in: brand pink owner, green visitor, a member's {@link MemberRole role} colour.
     * The display name is global, which fits since {@link HouseTab} already trims the list to the same plot. Recomputed on every {@code AddEntityToInstanceEvent} via {@code PresenceManager}; a role changed while they stand still shows on their next move or relog.
     */
    private static String globeColor(Player player) {
        Relationship relationship = Access.relationshipOf(player);
        return switch (relationship) {
            case OWNER -> VisualIdentity.PRIMARY;
            case TRUSTED -> memberColor(player);
            case VISITOR -> VISITOR_GLOBE;
            // ADMIN is never returned by relationshipOf; NONE is outside any house or world.
            default -> NEUTRAL_GLOBE;
        };
    }

    private static String memberColor(Player player) {
        var houses = SandboxServices.houses();
        House house = houses == null ? null : houses.byInstance(player.getInstance());
        MemberRole role = house == null ? null : house.members().role(player.getUuid());
        return role == null ? VISITOR_GLOBE : role.color();
    }

    private void applyHeaderFooter(Player player) {
        // Middle line is location-aware: a house shows name and owner (banked stars in the footer), a custom world its name and type, else a plain welcome. Without this the house-only %house_name% / %house_owner% tokens blank to a dash in a world.
        String context;
        String contextStats;
        if (inWorld(player)) {
            context = VisualIdentity.TARGET + "🌎 &f%world_name% &8• &7%world_type%";
            contextStats = VisualIdentity.ONLINE + "● &f%server_online% &7online &8• &7%world_type% world";
        } else if (inHouse(player)) {
            context = VisualIdentity.SELECTION + "⌂ &f%house_name% &8• &7by %house_owner%";
            contextStats = VisualIdentity.CTA + "★ &f%house_stars% &7stars &8• "
                    + VisualIdentity.ONLINE + "● &f%server_online% &7online";
        } else {
            context = VisualIdentity.PRIMARY + "✦ &fBuild without limits";
            contextStats = VisualIdentity.ONLINE + "● &f%server_online% &7online";
        }
        Component header = joinLines(
                Component.empty(),
                Text.color(VisualIdentity.BRAND_TITLE),
                Text.color("&8" + VisualIdentity.CREATIVE_SANDBOX_LABEL),
                Component.empty(),
                Placeholders.render(player, context),
                Component.empty());
        Component footer = joinLines(
                Component.empty(),
                Placeholders.render(player, contextStats),
                Placeholders.render(player, "&7Ping &f%player_ping%ms"),
                Component.empty(),
                Text.color(VisualIdentity.INFRA + VisualIdentity.CREDIT),
                Component.empty());
        player.sendPlayerListHeaderAndFooter(header, footer);
    }

    private static boolean inWorld(Player player) {
        var worlds = SandboxServices.worlds();
        return worlds != null && worlds.byInstance(player.getInstance()) != null;
    }

    private static boolean inHouse(Player player) {
        var houses = SandboxServices.houses();
        return houses != null && houses.byInstance(player.getInstance()) != null;
    }

    private static Component joinLines(Component... lines) {
        Component out = Component.empty();
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) {
                out = out.append(Component.newline());
            }
            out = out.append(lines[i]);
        }
        return out;
    }
}
