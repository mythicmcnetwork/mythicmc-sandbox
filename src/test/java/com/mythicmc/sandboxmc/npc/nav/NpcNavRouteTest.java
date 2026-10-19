package com.mythicmc.sandboxmc.npc.nav;

import net.minestom.server.coordinate.Pos;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The patrol route parser reads text a player typed into an anvil: a typo in one leg must not lose the rest of the route. */
class NpcNavRouteTest {

    @Test
    void parsesWaypoints() {
        List<Pos> route = NpcNav.parseRoute("10,64,10; -5.5, 70 , 3");
        assertEquals(2, route.size());
        assertEquals(new Pos(10, 64, 10), route.get(0));
        assertEquals(new Pos(-5.5, 70, 3), route.get(1));
    }

    @Test
    void skipsMalformedLegsWithoutLosingTheRoute() {
        List<Pos> route = NpcNav.parseRoute("1,2,3; oops; 4,5; 7,8,9; ; 10,11,12,13");
        assertEquals(List.of(new Pos(1, 2, 3), new Pos(7, 8, 9)), route);
    }

    @Test
    void emptyInputIsAnEmptyRoute() {
        assertTrue(NpcNav.parseRoute(null).isEmpty());
        assertTrue(NpcNav.parseRoute("   ").isEmpty());
    }
}
