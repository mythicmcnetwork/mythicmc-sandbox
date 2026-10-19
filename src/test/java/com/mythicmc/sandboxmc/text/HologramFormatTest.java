package com.mythicmc.sandboxmc.text;

import com.mythicmc.sandboxmc.core.text.RichText;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentIteratorType;
import net.kyori.adventure.text.ObjectComponent;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.object.SpriteObjectContents;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The hologram brace tokens {@code {#RRGGBB:#RRGGBB}} and {@code {icon:diamond_sword}}; a line without one is unchanged.
 * The icon cases pin a best-effort material-to-sprite mapping the server cannot verify (it has no assets).
 */
class HologramFormatTest {

    @Test
    void plainLegacyIsUntouched() {
        Component rendered = RichText.render("&7Online: &f12");
        assertEquals("Online: 12", plain(rendered));
        assertEquals(NamedTextColor.GRAY, colors(rendered).getFirst());
    }

    @Test
    void gradientSpreadsAcrossTheRun() {
        List<TextColor> colors = colors(RichText.render("{#ff0000:#00ff00}abcde"));
        assertEquals(5, colors.size());
        assertEquals(TextColor.fromHexString("#ff0000"), colors.getFirst());
        assertEquals(TextColor.fromHexString("#00ff00"), colors.getLast());
    }

    @Test
    void gradientKeepsBold() {
        Component rendered = RichText.render("&l{#ff0000:#0000ff}ab");
        assertEquals("ab", plain(rendered));
        assertTrue(texts(rendered).stream().allMatch(p -> p.style().hasDecoration(TextDecoration.BOLD)));
        assertEquals(TextColor.fromHexString("#0000ff"), colors(rendered).getLast());
    }

    @Test
    void gradientOverridesALegacyColourInsideItsRun() {
        List<TextColor> colors = colors(RichText.render("{#ff0000:#ff0000}a&fb"));
        assertEquals(2, colors.size());
        assertTrue(colors.stream().allMatch(c -> TextColor.fromHexString("#ff0000").equals(c)));
    }

    @Test
    void gradientEndsAtTheNextGradient() {
        Component rendered = RichText.render("{#ff0000:#ff0000}ab{#00ff00:#00ff00}cd");
        List<TextColor> colors = colors(rendered);
        assertEquals(TextColor.fromHexString("#ff0000"), colors.get(0));
        assertEquals(TextColor.fromHexString("#00ff00"), colors.getLast());
    }

    @Test
    void gradientTakesAtMostFourColours() {
        assertEquals(4, colors(RichText.render("{#ff0000:#00ff00:#0000ff:#ffffff}abcd")).size());
        assertEquals("{#ff0000:#00ff00:#0000ff:#ffffff:#000000}abcd",
                plain(RichText.render("{#ff0000:#00ff00:#0000ff:#ffffff:#000000}abcd")));
    }

    @Test
    void iconBecomesAnItemSprite() {
        assertEquals("minecraft:item/diamond_sword", sprite("{icon:diamond_sword}"));
        assertEquals("minecraft:item/diamond_sword", sprite("{icon:DIAMOND_SWORD}"));
        assertEquals("minecraft:blocks", atlas("{icon:diamond_sword}"));
    }

    @Test
    void blockIconsUseTheirBlockTexture() {
        assertEquals("minecraft:block/stone", sprite("{icon:stone}"));
        assertEquals("minecraft:block/oak_planks", sprite("{icon:oak_planks}"));
    }

    @Test
    void blockItemsDrawnFlatKeepTheirItemTexture() {
        assertEquals("minecraft:item/oak_door", sprite("{icon:oak_door}"));
        assertEquals("minecraft:item/white_bed", sprite("{icon:white_bed}"));
        assertEquals("minecraft:item/cake", sprite("{icon:cake}"));
        assertEquals("minecraft:item/oak_sign", sprite("{icon:oak_sign}"));
    }

    @Test
    void anIconSurvivesInsideAGradientWithoutTakingAColour() {
        Component rendered = RichText.render("{#ff0000:#00ff00}ab{icon:emerald}cd");
        assertEquals(4, colors(rendered).size());
        ObjectComponent icon = icons(rendered).getFirst();
        assertTrue(icon.style().isEmpty());
    }

    @Test
    void anUnknownMaterialStaysOnScreen() {
        assertEquals("{icon:not_a_real_item} hi", plain(RichText.render("{icon:not_a_real_item} hi")));
        assertEquals("{#f00}hi", plain(RichText.render("{#f00}hi")));
    }

    @Test
    void placeholderTextSurvivesTheTokenPass() {
        assertEquals("Online: 12", plain(RichText.render("{#ff0000:#00ff00}Online: 12")));
    }

    private static String plain(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }

    private static String sprite(String input) {
        return contents(input).sprite().asString();
    }

    private static String atlas(String input) {
        return contents(input).atlas().asString();
    }

    private static SpriteObjectContents contents(String input) {
        ObjectComponent icon = icons(RichText.render(input)).getFirst();
        assertNotNull(icon);
        assertTrue(icon.contents() instanceof SpriteObjectContents);
        return (SpriteObjectContents) icon.contents();
    }

    private static List<ObjectComponent> icons(Component root) {
        List<ObjectComponent> found = new ArrayList<>();
        for (Component part : root.iterable(ComponentIteratorType.DEPTH_FIRST)) {
            if (part instanceof ObjectComponent object) {
                found.add(object);
            }
        }
        return found;
    }

    private static List<TextComponent> texts(Component root) {
        List<TextComponent> found = new ArrayList<>();
        for (Component part : root.iterable(ComponentIteratorType.DEPTH_FIRST)) {
            if (part instanceof TextComponent text && !text.content().isEmpty()) {
                found.add(text);
            }
        }
        return found;
    }

    private static List<TextColor> colors(Component root) {
        List<TextColor> found = new ArrayList<>();
        for (TextComponent text : texts(root)) {
            for (int i = 0; i < text.content().codePointCount(0, text.content().length()); i++) {
                found.add(text.style().color());
            }
        }
        return found;
    }
}
