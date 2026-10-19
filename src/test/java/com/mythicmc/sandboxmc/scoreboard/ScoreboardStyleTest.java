package com.mythicmc.sandboxmc.scoreboard;

import com.mythicmc.sandboxmc.ux.VisualIdentity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScoreboardStyleTest {

    @Test
    void newHouseUsesTheRefreshedKloonInspiredStyle(@TempDir Path dir) {
        ScoreboardConfig config = ScoreboardConfig.load(dir);

        assertEquals(VisualIdentity.BOARD_TITLE, config.title());
        // Section headers carry the title's own colour, and the credit the same infra pink the tab
        // footer gives it.
        assertTrue(config.lines().contains(VisualIdentity.PRIMARY + VisualIdentity.PROFILE_LABEL));
        assertTrue(config.lines().contains(VisualIdentity.PRIMARY + VisualIdentity.SANDBOX_LABEL));
        assertTrue(config.lines().contains(VisualIdentity.INFRA + VisualIdentity.CREDIT));
        assertTrue(config.lines().size() <= ScoreboardConfig.MAX_LINES);

        assertEquals(VisualIdentity.BOARD_TITLE, WorldBoard.TITLE);
        assertTrue(WorldBoard.lines().contains(VisualIdentity.PRIMARY + VisualIdentity.WORLD_LABEL));
        assertTrue(WorldBoard.lines().contains(VisualIdentity.INFRA + VisualIdentity.CREDIT));
        assertTrue(WorldBoard.lines().size() <= ScoreboardConfig.MAX_LINES);
    }
}
