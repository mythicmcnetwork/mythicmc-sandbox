package com.mythicmc.sandboxmc.engine;

import com.mythicmc.sandboxmc.moderation.TextFilter;
import com.mythicmc.sandboxmc.util.SandboxPaths;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class RenderFilterTest {

    // Wordlists are operator-supplied under data/wordlists/; the test provides its own.
    @BeforeAll
    static void load() throws java.io.IOException {
        java.nio.file.Path blocked = SandboxPaths.data("wordlists", "blocked_en.txt");
        java.nio.file.Files.createDirectories(blocked.getParent());
        java.nio.file.Files.writeString(blocked, "porn\n");
        TextFilter.load();
    }

    @Test
    void wordSplitAcrossVariablesIsBlocked() {
        ActionContext ctx = new Engine().context(null, null);
        ctx.setVar("a", "po");
        ctx.setVar("b", "rn");
        assertNull(ctx.render("%var_a%%var_b%"));
        assertNull(ctx.resolveShown("%var_a%%var_b%"));
        assertNull(ctx.expandVarsShown("%var_a%%var_b%"));
    }

    @Test
    void wordSplitByColourCodeIsBlocked() {
        ActionContext ctx = new Engine().context(null, null);
        assertNull(ctx.render("po&crn"));
    }

    @Test
    void cleanTextRenders() {
        ActionContext ctx = new Engine().context(null, null);
        ctx.setVar("a", "hello");
        assertNotNull(ctx.render("%var_a% there"));
    }
}
