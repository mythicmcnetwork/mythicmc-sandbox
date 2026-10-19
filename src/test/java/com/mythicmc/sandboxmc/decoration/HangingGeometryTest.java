package com.mythicmc.sandboxmc.decoration;

import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.utils.Direction;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Wrong geometry renders as a client bug (mirrored or offset art) and never throws, so it is pinned here. */
class HangingGeometryTest {

    /** Right is the counter-clockwise turn: a painting facing south is viewed from the north, whose right is east. */
    @Test
    void rightIsTheViewersRightNotThePaintings() {
        assertEquals(Direction.EAST, Hangings.right(Direction.SOUTH));
        assertEquals(Direction.WEST, Hangings.right(Direction.NORTH));
        assertEquals(Direction.NORTH, Hangings.right(Direction.EAST));
        assertEquals(Direction.SOUTH, Hangings.right(Direction.WEST));
    }

    @Test
    void aSingleBlockHangingCoversOnlyItsAnchor() {
        BlockVec anchor = new BlockVec(10, 70, 10);
        assertEquals(List.of(anchor), Hangings.cells(anchor, Direction.SOUTH, 1, 1));
    }

    /** Odd sides centre on the anchor, even sides start at it (the painting grows up and right). */
    @Test
    void evenSidesGrowFromTheAnchorAndOddSidesCentreOnIt() {
        BlockVec anchor = new BlockVec(0, 70, 0);

        List<BlockVec> square = Hangings.cells(anchor, Direction.SOUTH, 2, 2);
        assertEquals(4, square.size());
        assertTrue(square.contains(new BlockVec(0, 70, 0)), "the anchor itself");
        assertTrue(square.contains(new BlockVec(1, 70, 0)), "one to the viewer's right");
        assertTrue(square.contains(new BlockVec(0, 71, 0)), "one up");
        assertTrue(square.contains(new BlockVec(1, 71, 0)), "and the far corner");

        List<BlockVec> odd = Hangings.cells(anchor, Direction.SOUTH, 3, 3);
        assertEquals(9, odd.size());
        assertTrue(odd.contains(new BlockVec(-1, 69, 0)), "down and to the viewer's left");
        assertTrue(odd.contains(new BlockVec(1, 71, 0)), "up and to the viewer's right");
    }

    @Test
    void theFootprintTurnsWithTheFacing() {
        BlockVec anchor = new BlockVec(0, 70, 0);
        List<BlockVec> east = Hangings.cells(anchor, Direction.EAST, 2, 1);
        assertEquals(List.of(new BlockVec(0, 70, 0), new BlockVec(0, 70, -1)), east,
                "right of east is north, so the second block is one down in Z");
    }

    /** Odd sides centre on the anchor; even sides sit half a block along. */
    @Test
    void theEntitySitsAtTheCentreOfTheArtAgainstTheWall() {
        BlockVec anchor = new BlockVec(0, 70, 0);

        Pos single = Hangings.position(anchor, Direction.SOUTH, 1, 1);
        assertEquals(0.5, single.x(), 1e-9, "centred on the anchor across");
        assertEquals(70.5, single.y(), 1e-9, "and up");
        assertEquals(0.5 - 0.46875, single.z(), 1e-9, "pushed back onto the wall it hangs on");

        Pos wide = Hangings.position(anchor, Direction.SOUTH, 2, 2);
        assertEquals(1.0, wide.x(), 1e-9, "half a block right of the anchor's centre");
        assertEquals(71.0, wide.y(), 1e-9, "and half a block up");
    }

    @Test
    void facingCarriesVanillasYawAndPitch() {
        assertEquals(0f, Hangings.yaw(Direction.SOUTH));
        assertEquals(90f, Hangings.yaw(Direction.WEST));
        assertEquals(180f, Hangings.yaw(Direction.NORTH));
        assertEquals(270f, Hangings.yaw(Direction.EAST));

        assertEquals(0f, Hangings.pitch(Direction.NORTH), "a wall frame is flat");
        assertEquals(-90f, Hangings.pitch(Direction.UP), "a floor frame faces up");
        assertEquals(90f, Hangings.pitch(Direction.DOWN), "a ceiling frame faces down");
    }
}
