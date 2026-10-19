package com.mythicmc.sandboxmc.house;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class HouseVisitsTest {
    @Test void acceptsOnlyOriginalOnlineSessionAndUnchangedVisitContext() {
        Object player = new Object(), world = new Object(), menu = new Object();
        var pending = new HouseVisits.Snapshot(player, world, menu, 7);
        assertTrue(pending.matches(player, world, menu, 7, true));
        assertFalse(pending.matches(new Object(), world, menu, 7, true), "same UUID reconnect is a different session");
        assertFalse(pending.matches(player, world, menu, 7, false), "disconnected scheduler cannot deliver");
        assertFalse(pending.matches(player, new Object(), menu, 7, true), "another world supersedes the destination");
        assertFalse(pending.matches(player, world, null, 7, true), "closing the menu cancels the request");
        assertFalse(pending.matches(player, world, new Object(), 7, true), "opening another menu cancels the request");
        assertFalse(pending.matches(player, world, menu, 8, true), "same-world teleport supersedes the destination");
    }
    @Test void commandWithoutMenuRemainsValidUntilAnotherActionOpensAMenu() {
        Object player = new Object(), world = new Object();
        var pending = new HouseVisits.Snapshot(player, world, null, 11);
        assertTrue(pending.matches(player, world, null, 11, true));
        assertFalse(pending.matches(player, world, new Object(), 11, true));
    }
}
