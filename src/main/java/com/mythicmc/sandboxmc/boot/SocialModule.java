package com.mythicmc.sandboxmc.boot;

import com.mythicmc.sandboxmc.core.hologram.Hologram;
import com.mythicmc.sandboxmc.core.placeholder.Placeholders;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.chat.ChatFormatter;
import com.mythicmc.sandboxmc.house.BoardFunction;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.JoinAnnounce;
import com.mythicmc.sandboxmc.menu.HouseSettingsEditor;
import com.mythicmc.sandboxmc.menu.MembersEditor;
import com.mythicmc.sandboxmc.menu.ScoreboardEditor;
import com.mythicmc.sandboxmc.presence.PresenceManager;
import com.mythicmc.sandboxmc.scoreboard.Board;
import com.mythicmc.sandboxmc.scoreboard.ScriptedBoards;
import com.mythicmc.sandboxmc.stars.StarService;
import com.mythicmc.sandboxmc.stars.StarStore;
import com.mythicmc.sandboxmc.tab.HouseTab;
import com.mythicmc.sandboxmc.util.SandboxPaths;
import net.minestom.server.entity.Player;
import net.minestom.server.event.instance.AddEntityToInstanceEvent;
import net.minestom.server.event.instance.RemoveEntityFromInstanceEvent;

final class SocialModule {

    private SocialModule() {
    }

    static void install(BootContext ctx) {
        ctx.starStore = new StarStore(SandboxPaths.data("players", "stars.json"));
        ctx.stars = new StarService(ctx.starStore);
        // So a plot upgrade snapshots the plot before it changes shape.
        ctx.stars.backups(ctx.backups);
        SandboxServices.setStars(ctx.stars);
        StarService stars = ctx.stars;
        Placeholders.registerDefaults();
        Hologram.startRefreshLoop();
        // The saved per-house config is only the fallback until a sandbox's board function has run
        // (house.BoardFunction).
        ctx.scriptedBoards = new ScriptedBoards();
        ctx.board = new Board(ctx.houses::scoreboardFor, ctx.scriptedBoards);
        new PresenceManager(ctx.board).register(ctx.events);
        HouseTab.register(ctx.events);
        new ChatFormatter().register(ctx.events);
        ScoreboardEditor.init(ctx.houses);
        HouseSettingsEditor.init(ctx.houses);
        MembersEditor.init(ctx.houses, ctx.skins, ctx.mail);

        // An invite lasts exactly one visit: the door shuts when a guest leaves, else /invite builds a
        // permanent allowlist.
        ctx.events.addListener(RemoveEntityFromInstanceEvent.class, event -> {
            if (event.getEntity() instanceof Player leaving) {
                ctx.houses.revokeInviteOnLeave(event.getInstance(), leaving.getUuid());
            }
        });

        Board board = ctx.board;
        ctx.events.addListener(AddEntityToInstanceEvent.class, event -> {
            if (event.getEntity() instanceof Player player) {
                House house = ctx.houses.byInstance(event.getInstance());
                if (house != null && !house.owner().equals(player.getUuid())) {
                    if (house.guestbook().recordVisit(player.getUuid(), player.getUsername())) {
                        stars.rewardVisit(house, player);
                    }
                }
                if (house != null) {
                    House entered = house;
                    player.scheduler().scheduleNextTick(() -> BoardFunction.onEnter(entered, player));
                    // Next tick, once the joiner is in the instance, so broadcast_house reaches them
                    // too.
                    player.scheduler().scheduleNextTick(() -> JoinAnnounce.onEnter(entered, player));
                }
                player.scheduler().scheduleNextTick(() -> board.refresh(player));
            }
        });
    }
}
