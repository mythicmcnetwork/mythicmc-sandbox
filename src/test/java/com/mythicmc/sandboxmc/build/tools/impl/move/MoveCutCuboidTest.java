package com.mythicmc.sandboxmc.build.tools.impl.move;

import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.Vec;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Overlap arithmetic behind Move's Cut. Move pastes at the offset, then clears what the paste vacated; clearing the
 * ENTIRE source cuboid silently deleted blocks the paste had just written into the overlap.
 * {@code BoundingBox(width, height, depth, min)}: cuboids below are a size plus the corner they start at.
 */
class MoveCutCuboidTest {

    private final MoveTool tool = new MoveTool();

    private static BoundingBox selection() {
        return new BoundingBox(10, 4, 4, new Vec(0, 0, 0));
    }

    @Test
    void aMoveFurtherThanTheSelectionVacatesTheWholeThing() {
        // Push 10 on a 10-long selection: no overlap, so Cut may clear all of it.
        BoundingBox cut = tool.computeCutCuboid(selection(), new Vec(10, 0, 0));

        assertEquals(10.0, cut.width(), 1e-9, "the whole 10-wide selection is vacated");
        assertEquals(0.0, cut.minX(), 1e-9);
        assertEquals(10.0, cut.maxX(), 1e-9);
    }

    @Test
    void aMoveShorterThanTheSelectionSparesTheOverlap() {
        // Push 3 on a 10-long selection: blocks 3..10 are covered by the paste, only the first 3 are vacated.
        // Clearing all 10 is the data-loss bug.
        BoundingBox cut = tool.computeCutCuboid(selection(), new Vec(3, 0, 0));

        assertEquals(3.0, cut.width(), 1e-9,
                "only the uncovered slice is cut, not the whole selection");
        assertEquals(0.0, cut.minX(), 1e-9, "the cut starts at the trailing face");
        assertEquals(3.0, cut.maxX(), 1e-9, "and stops where the pasted copy begins");
        assertTrue(cut.width() < selection().width(), "a short move must never cut the whole source");
    }

    @Test
    void aNegativeMoveCutsFromTheOtherEnd() {
        BoundingBox cut = tool.computeCutCuboid(selection(), new Vec(-3, 0, 0));

        assertEquals(3.0, cut.width(), 1e-9);
        assertEquals(7.0, cut.minX(), 1e-9, "pushing -X vacates the +X end");
        assertEquals(10.0, cut.maxX(), 1e-9);
    }

    @Test
    void theCutIsAlwaysInsideTheOriginalSelection() {
        // Cut must never clear outside the source.
        BoundingBox source = selection();
        for (Vec push : new Vec[]{
                new Vec(1, 0, 0), new Vec(5, 0, 0), new Vec(25, 0, 0),
                new Vec(-1, 0, 0), new Vec(-25, 0, 0),
                new Vec(0, 2, 0), new Vec(0, 0, 2), new Vec(0, 0, -7)}) {
            BoundingBox cut = tool.computeCutCuboid(source, push);
            assertTrue(cut.minX() >= source.minX() - 1e-9 && cut.maxX() <= source.maxX() + 1e-9,
                    "cut escaped the selection on X for push " + push);
            assertTrue(cut.minY() >= source.minY() - 1e-9 && cut.maxY() <= source.maxY() + 1e-9,
                    "cut escaped the selection on Y for push " + push);
            assertTrue(cut.minZ() >= source.minZ() - 1e-9 && cut.maxZ() <= source.maxZ() + 1e-9,
                    "cut escaped the selection on Z for push " + push);
        }
    }

    @Test
    void aMoveOnAShallowAxisStillOnlyCutsWhatItVacated() {
        BoundingBox cut = tool.computeCutCuboid(selection(), new Vec(0, 0, 2));

        assertEquals(2.0, cut.depth(), 1e-9);
        assertEquals(10.0, cut.width(), 1e-9, "the axes not being pushed are untouched");
        assertEquals(4.0, cut.height(), 1e-9);
    }
}
