package com.mythicmc.sandboxmc.security;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.text.Text;
import com.mythicmc.sandboxmc.house.HouseSettings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentIteratorType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A sandbox name is attacker-controlled text read by MiniMessage and legacy colour codes, and drawn to other
 * players. MiniMessage was reachable: {@code Msg.success("...<green>" + name)} parsed the name's tags, so
 * {@code <click:run_command:/kill>} ran a command on click.
 */
class SandboxNameInjectionTest {

    private static final List<String> HOSTILE = List.of(
            "'; DROP TABLE sandbox.audit_events; --",
            "Robert'); DROP TABLE houses;--",
            "<click:run_command:'/kill @a'>Free stars!</click>",
            "<click:open_url:'https://evil.example'>Click me</click>",
            "<insert:/op me>hover me</insert>",
            "<hover:show_text:'gotcha'>plain looking</hover>",
            "%stat_top_1_kills%",
            "<red><bold>".repeat(40));

    /** Nothing rewrites the name on the way to disk: staff read back what the player chose, and honest apostrophes survive. */
    @Test
    void hostileNamesSurviveStorageExactly(@TempDir Path dir) {
        for (String hostile : HOSTILE) {
            HouseSettings settings = HouseSettings.load(dir, 1);
            settings.setName(hostile);
            assertTrue(settings.save(), "saving should succeed for " + hostile);

            HouseSettings reloaded = HouseSettings.load(dir, 1);
            assertEquals(hostile, reloaded.name(),
                    "the name must round-trip byte for byte, not be escaped or truncated");
        }
    }

    /** A name rendered through {@link Text#color} may colour itself and do nothing else: no click, hover or insertion. */
    @Test
    void aRenderedNameCanNeverCarryAnEvent() {
        for (String hostile : HOSTILE) {
            assertNoEvents(Text.color(hostile), hostile);
            assertNoEvents(MiniText.mm("<gray>Deleting <white>").append(Text.color(hostile)), hostile);
        }
    }

    /**
     * Counterexample: MiniMessage really does build a click event from these payloads. Without it the test above
     * would pass vacuously and keep passing if {@code Text.color} were swapped for a MiniMessage parse.
     */
    @Test
    void concatenatingANameIntoMiniMessageIsWhatWeAreDefendingAgainst() {
        String hostile = "<click:run_command:'/kill @a'>Free stars!</click>";
        Component unsafe = MiniText.mm("<gray>Deleting <white>" + hostile);
        assertTrue(hasEvent(unsafe),
                "if this stops being true the payload changed, not the risk - update it, do not delete it");
    }

    /** Colour codes are free but must not buy length: the cap is on visible characters. */
    @Test
    void colourCodesDoNotCountTowardsTheNameCap() {
        String padded = "&#FF0000&#00FF00&#0000FF&aHello";
        assertEquals(5, Text.visibleLength(padded), "only the visible letters count");

        String tooLong = "x".repeat(HouseSettings.MAX_NAME_LENGTH + 1);
        assertTrue(Text.visibleLength(tooLong) > HouseSettings.MAX_NAME_LENGTH,
                "and the cap still catches a genuinely long name");
    }

    private static void assertNoEvents(Component component, String from) {
        assertFalse(hasEvent(component),
                "a rendered sandbox name must carry no click/hover/insertion, but this one did: " + from);
    }

    private static boolean hasEvent(Component root) {
        for (Component part : root.iterable(ComponentIteratorType.DEPTH_FIRST)) {
            if (part.clickEvent() != null || part.hoverEvent() != null || part.insertion() != null) {
                return true;
            }
        }
        return false;
    }
}
