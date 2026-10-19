package com.mythicmc.sandboxmc.menu;

import module java.base;

import com.mythicmc.sandboxmc.menu.SandboxFeatures.Category;
import com.mythicmc.sandboxmc.menu.SandboxFeatures.Feature;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FeatureSearchTest {

    private static Feature feature(Category category, String label, String cmd, String description, String... keywords) {
        return new Feature(category, "minecraft:stone", "#FFFFFF", "*", label, cmd, description, List.of(keywords), true, _ -> {});
    }

    private static final Feature NPCS = feature(Category.CONTENT, "NPCs", "npcs",
            "Place and configure interactive NPCs on your plot.", "villager", "characters");
    private static final Feature DIALOGUES = feature(Category.CONTENT, "Dialogues", "dialogues",
            "Build branching conversations your NPCs can open.", "conversation", "talk");
    private static final Feature HOLOGRAMS = feature(Category.CONTENT, "Holograms", "holo",
            "Place floating text displays around your sandbox.", "text", "floating");
    private static final Feature GAME_RULES = feature(Category.LOGIC, "Game Rules", "gamerules",
            "Set the guest gamemode, fall damage, flight and a locked time of day.", "fly", "time");
    private static final Feature MANAGE = feature(Category.SANDBOX, "Manage Sandbox", "sandbox",
            "Rename it, change its icon, set its category or publish it.", "rename", "icon", "publish");

    private static final List<Feature> ALL = List.of(DIALOGUES, NPCS, HOLOGRAMS, GAME_RULES, MANAGE);

    private static List<Feature> search(String query, boolean fuzzy) {
        FeatureSearch search = new FeatureSearch();
        search.fuzzy(fuzzy);
        search.setQuery(query);
        return search.apply(ALL);
    }

    @Test
    void nameHitOutranksDescriptionHit() {
        List<Feature> hits = search("npc", true);
        assertEquals(NPCS, hits.getFirst());
        assertTrue(hits.contains(DIALOGUES), "Dialogues mentions NPCs in its description");
    }

    @Test
    void keywordFindsAScreenByWhatItDoes() {
        assertEquals(List.of(MANAGE), search("rename", false));
        assertEquals(GAME_RULES, search("fly", false).getFirst());
    }

    @Test
    void everyWordMustMatch() {
        assertEquals(List.of(GAME_RULES), search("time rules", false));
        assertTrue(search("time banana", true).isEmpty());
    }

    @Test
    void fuzzyForgivesTyposAndAbbreviationsStrictDoesNot() {
        assertEquals(HOLOGRAMS, search("hologarm", true).getFirst());
        assertEquals(GAME_RULES, search("gmrl", true).getFirst());
        assertTrue(search("hologarm", false).isEmpty());
    }

    @Test
    void blankQueryKeepsTheOriginalOrder() {
        assertEquals(ALL, search("  ", true));
    }
}
