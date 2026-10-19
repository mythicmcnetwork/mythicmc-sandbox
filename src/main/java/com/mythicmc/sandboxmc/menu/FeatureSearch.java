package com.mythicmc.sandboxmc.menu;

import module java.base;

import com.mythicmc.sandboxmc.core.gui.listing.search.MenuSearch;
import com.mythicmc.sandboxmc.menu.SandboxFeatures.Feature;

/** Ranked search: name outranks keyword outranks description. Fuzzy also matches typos and abbreviations. */
final class FeatureSearch extends MenuSearch<Feature> {

    FeatureSearch() {
        super(Feature::label);
        fuzzy(true);
    }

    @Override
    public List<Feature> apply(List<Feature> things) {
        String query = getQuery();
        if (query == null || query.isBlank()) {
            return things;
        }
        String[] tokens = query.toLowerCase(Locale.ROOT).trim().split("\\s+");
        record Scored(Feature feature, int score, int order) {}
        List<Scored> hits = new ArrayList<>();
        for (int i = 0; i < things.size(); i++) {
            int score = score(things.get(i), tokens, isFuzzy());
            if (score > 0) {
                hits.add(new Scored(things.get(i), score, i));
            }
        }
        hits.sort(Comparator.comparingInt(Scored::score).reversed().thenComparingInt(Scored::order));
        return hits.stream().map(Scored::feature).toList();
    }

    static int score(Feature feature, String[] tokens, boolean fuzzy) {
        String label = feature.label().toLowerCase(Locale.ROOT);
        String cmd = feature.cmd() == null ? "" : feature.cmd().toLowerCase(Locale.ROOT);
        String keywords = String.join(" ", feature.keywords()).toLowerCase(Locale.ROOT);
        String category = feature.category().label.toLowerCase(Locale.ROOT);
        String description = feature.description().toLowerCase(Locale.ROOT);

        int total = 0;
        for (String token : tokens) {
            int best = Math.max(field(label, token, fuzzy, 100),
                    Math.max(field(cmd, token, fuzzy, 90),
                    Math.max(field(keywords, token, fuzzy, 60),
                    Math.max(field(category, token, fuzzy, 30),
                            field(description, token, false, 20)))));
            if (best == 0) {
                return 0;
            }
            total += best;
        }
        return total;
    }

    private static int field(String text, String token, boolean fuzzy, int weight) {
        if (text.isEmpty()) {
            return 0;
        }
        int best = 0;
        for (String word : text.split("[^a-z0-9_%]+")) {
            if (word.isEmpty()) {
                continue;
            }
            if (word.equals(token)) {
                return weight;
            }
            if (word.startsWith(token)) {
                best = Math.max(best, weight * 3 / 4);
            } else if (fuzzy && token.length() >= 3 && closeEnough(word, token)) {
                best = Math.max(best, weight / 3);
            }
        }
        if (best == 0 && text.contains(token)) {
            best = weight / 2;
        }
        return best;
    }

    private static boolean closeEnough(String word, String token) {
        if (token.length() < 4) {
            return subsequence(token, word); // one edit in three letters matches nearly anything
        }
        int allowed = token.length() >= 7 ? 2 : 1;
        // Against the word's own start too, so a typo in a prefix ("hologarm") still finds "holograms".
        String prefix = word.substring(0, Math.min(word.length(), token.length()));
        return distance(prefix, token) <= allowed || distance(word, token) <= allowed || subsequence(token, word);
    }

    private static boolean subsequence(String needle, String haystack) {
        if (needle.charAt(0) != haystack.charAt(0)) {
            return false;
        }
        int j = 0;
        for (int i = 0; i < haystack.length() && j < needle.length(); i++) {
            if (haystack.charAt(i) == needle.charAt(j)) {
                j++;
            }
        }
        return j == needle.length();
    }

    private static int distance(String a, String b) {
        int[] prev = new int[b.length() + 1];
        int[] cur = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            prev[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            cur[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
            }
            int[] swap = prev;
            prev = cur;
            cur = swap;
        }
        return prev[b.length()];
    }
}
