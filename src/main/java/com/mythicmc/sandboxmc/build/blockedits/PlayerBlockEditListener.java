package com.mythicmc.sandboxmc.build.blockedits;

import com.mythicmc.sandboxmc.build.events.EventHandler;
import com.mythicmc.sandboxmc.build.blockedits.authorization.BlockEditAuthorizationEvent;
import com.mythicmc.sandboxmc.build.blockedits.authorization.BlockEditDenial;
import com.mythicmc.sandboxmc.build.blockedits.byhand.CreativeBlockBrokenByHandEvent;
import com.mythicmc.sandboxmc.build.blockedits.byhand.CreativeBlockPlacedByHandEvent;
import com.mythicmc.sandboxmc.build.mode.BuildMode;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.event.EventDispatcher;
import net.minestom.server.event.player.PlayerBlockBreakEvent;
import net.minestom.server.event.player.PlayerBlockPlaceEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class PlayerBlockEditListener {
    private static final Logger LOG = LoggerFactory.getLogger(PlayerBlockEditListener.class);

    @EventHandler
    public void onBreak(PlayerBlockBreakEvent breakEvent) {
        if (!BuildMode.canEdit(breakEvent.getPlayer())) {
            return;
        }
        BlockEditAuthorizationEvent authorizeEvent = new BlockEditAuthorizationEvent(breakEvent);
        EventDispatcher.call(authorizeEvent);

        if (isDenied(authorizeEvent)) {
            breakEvent.setCancelled(true);
        } else {
            EventDispatcher.call(new CreativeBlockBrokenByHandEvent(breakEvent));
        }
    }

    @EventHandler
    public void onPlace(PlayerBlockPlaceEvent placeEvent) {
        if (!BuildMode.canEdit(placeEvent.getPlayer())) {
            return;
        }
        BlockEditAuthorizationEvent authorizeEvent = new BlockEditAuthorizationEvent(placeEvent);
        EventDispatcher.call(authorizeEvent);

        if (isDenied(authorizeEvent)) {
            placeEvent.setCancelled(true);
        } else {
            EventDispatcher.call(new CreativeBlockPlacedByHandEvent(placeEvent));
        }
    }

    // returns true if should cancel
    private boolean isDenied(BlockEditAuthorizationEvent event) {
        List<BlockEditDenial> authorizations = new ArrayList<>(event.getDenials());
        if (authorizations.isEmpty()) {
            return false;
        }

        List<BlockEditDenial> objections = authorizations.stream()
                .sorted(Comparator.comparingInt(e -> e.source().ordinal()))
                .toList();
        if (objections.isEmpty()) {
            return false;
        }

        BlockEditDenial blocker = objections.getLast();
        try {
            blocker.callbackIfBlocker().run();
        } catch (Throwable t) {
            LOG.error("Error in block authorization callback", t);
            event.getCreativePlayer().sendPit(NamedTextColor.RED,
                    Strings.text("build.blockedits.player-block-edit-listener.error-title"),
                    MiniText.mm(Strings.text("build.blockedits.player-block-edit-listener.error-message")));
        }
        return true;
    }
}
