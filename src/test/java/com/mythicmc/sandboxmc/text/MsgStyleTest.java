package com.mythicmc.sandboxmc.text;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Source-and-behaviour checks for the house style's line rules (plain errors, no banners or chevrons), kept in the default suite. */
class MsgStyleTest {

    private static final Path SANDBOX_SRC =
            Path.of("src/main/java/com/mythicmc/sandboxmc");

    private static final String PORTED_BUILD_SUITE = "/sandboxmc/build/";

    private static final Pattern STRING_LITERAL = Pattern.compile("\"((?:[^\"\\\\]|\\\\.)*)\"");

    private static String plain(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }

    @Test
    void refusalsAreAPlainSentenceWithNoBannerAndNoBoldCaps() {
        // House style: an error is not a moment to decorate. No symbol, no banner, no bold caps.
        Component line = Msg.plain(Msg.FAIL, "<red>Pick a slot between <aqua>1<red> and <aqua>5<red>.");
        assertEquals("Pick a slot between 1 and 5.", plain(line));
        assertFalse(line.hasDecoration(TextDecoration.BOLD), "a refusal is not bold");
    }

    @Test
    void usageIsALabelAndItsValueWithAColon() {
        // House style bans the chevron and uses a colon between a label and its value.
        assertEquals("Usage: /give <player> <item> [count]",
                plain(Msg.usageLine("/give \\<player> \\<item> [count]")));
    }

    @Test
    void theBannerStillShoutsSoTheDistinctionIsReal() {
        // Kept for the rare moment. If this ever renders the same as plain(), the rule has no teeth
        // and every caller may as well shout.
        Component banner = Msg.pit(Msg.SUCCESS, "dragons", "<gray>A bunch of dragons have spawned!");
        assertTrue(plain(banner).startsWith("DRAGONS!"), "a banner shouts its subject");
        assertFalse(plain(Msg.plain(Msg.SUCCESS, "<green>Saved.")).contains("!"),
                "a plain line has no banner to shout");
    }

    @Test
    void noSandboxStringUsesTheBannedChevron() throws IOException {
        // House style: never use >> or the double chevron, in any player-facing string.
        List<String> offenders = scan((path, literal) ->
                literal.contains("»") || literal.contains(">>"));
        assertTrue(offenders.isEmpty(),
                "The styling skill bans the double chevron in every player-facing string:\n"
                        + String.join("\n", offenders));
    }

    @Test
    void noRefusalDetailIsWrittenAsAShoutOrLeftGrey() throws IOException {
        // The two halves of the drift this test was written for: a refusal that ends in "!" is
        // shouting, and one still based on <gray> is not the red sentence the house style asks for.
        Pattern refusal = Pattern.compile(
                "Msg\\.(?:cant|fail|notFound|oops|error)\\(\\s*[^,]+,\\s*(\"(?:[^\"\\\\]|\\\\.)*\")");
        List<String> offenders = new ArrayList<>();
        for (Path path : sandboxSources()) {
            String text = Files.readString(path);
            Matcher m = refusal.matcher(text);
            while (m.find()) {
                String literal = m.group(1);
                if (literal.startsWith("\"<gray>")) {
                    offenders.add(path + ": refusal still based on <gray>: " + literal);
                }
                if (literal.endsWith("!\"")) {
                    offenders.add(path + ": refusal ends in an exclamation: " + literal);
                }
            }
        }
        assertTrue(offenders.isEmpty(),
                "The styling skill: errors are plain, red, and a clear sentence:\n" + String.join("\n", offenders));
    }

    @Test
    void everyCapabilityCanSayWhyItRefused() {
        // A gate is the command's condition, so its sentence is the only one the player ever hears.
        // A blank or generic one here is how "you can't use that here" got in front of everything.
        for (com.mythicmc.sandboxmc.permission.Capability capability
                : com.mythicmc.sandboxmc.permission.Capability.values()) {
            String refusal = capability.refusal();
            assertTrue(refusal != null && !refusal.isBlank(),
                    capability + " has no refusal sentence");
            assertNotEquals(com.mythicmc.sandboxmc.core.gui.MenuGate.GENERIC_REFUSAL, refusal,
                    capability + " still falls back to the generic refusal; say what is in the way");
            assertTrue(refusal.endsWith("."), capability + " refusal should be a sentence: " + refusal);
        }
    }

    private static void assertNotEquals(String unexpected, String actual, String message) {
        assertFalse(unexpected.equals(actual), message);
    }

    private interface LiteralCheck {
        boolean offends(Path path, String literal);
    }

    private static List<Path> sandboxSources() throws IOException {
        try (Stream<Path> walk = Files.walk(SANDBOX_SRC)) {
            return walk.filter(p -> p.toString().endsWith(".java"))
                    .filter(p -> !p.toString().replace('\\', '/').contains(PORTED_BUILD_SUITE))
                    .toList();
        }
    }

    private static List<String> scan(LiteralCheck check) throws IOException {
        List<String> offenders = new ArrayList<>();
        for (Path path : sandboxSources()) {
            String text = Files.readString(path);
            Matcher m = STRING_LITERAL.matcher(text);
            while (m.find()) {
                String literal = m.group(1);
                if (check.offends(path, literal)) {
                    offenders.add(path + ": " + literal);
                }
            }
        }
        return offenders;
    }
}
