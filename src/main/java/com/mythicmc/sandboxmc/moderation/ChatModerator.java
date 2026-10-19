package com.mythicmc.sandboxmc.moderation;

import java.util.List;
import java.util.Set;

/**
 * SLUR and SEXUAL block; PROFANITY is log-only. Matching runs on normalized text (token
 * equals/contains a term, or the compact form contains one). The sexual tier uses higher length
 * thresholds (6/7) so short terms stay whole-word only ("essex", "document" stay clean).
 */
public final class ChatModerator {

    public enum Category { NONE, SLUR, SEXUAL, PROFANITY }

    public record Result(Category category, String term, boolean directed) {
        static final Result CLEAN = new Result(Category.NONE, null, false);

        public boolean blocked() {
            return category == Category.SLUR || category == Category.SEXUAL;
        }
    }

    /** Second-person markers (EN + ES) that make profanity "directed at someone". */
    private static final Set<String> DIRECTED = Set.of(
            "you", "u", "ur", "youre", "yourself", "urself", "yall", "yourselves",
            "tu", "ti", "te", "vos", "usted", "ustedes", "sos", "eres", "vosotros");

    private final WordLists lists;

    public ChatModerator(WordLists lists) {
        this.lists = lists;
    }

    public Result scan(String message, Set<String> normalizedOnlineNames) {
        List<String> tokens = TextNormalizer.tokens(message);
        if (tokens.isEmpty()) {
            return Result.CLEAN;
        }
        String compact = TextNormalizer.compact(message);
        Set<String> wholeForms = TextNormalizer.wholeForms(tokens, List.of(compact));

        String slur = match(lists.slurs(), tokens, compact, wholeForms, 4, 5);
        if (slur != null) {
            return new Result(Category.SLUR, slur, isDirected(tokens, normalizedOnlineNames));
        }

        String sexual = match(lists.blocked(), tokens, compact, wholeForms, 6, 7);
        if (sexual != null) {
            return new Result(Category.SEXUAL, sexual, isDirected(tokens, normalizedOnlineNames));
        }

        String prof = match(lists.profanity(), tokens, compact, wholeForms, 3, 4);
        if (prof != null) {
            return new Result(Category.PROFANITY, prof, isDirected(tokens, normalizedOnlineNames));
        }
        return Result.CLEAN;
    }

    private static String match(Set<String> terms, List<String> tokens, String compact,
                                Set<String> wholeForms, int minTokenContains, int minCompactContains) {
        for (String term : terms) {
            if (wholeForms.contains(term)) {
                return term;
            }
            int len = term.length();
            if (len >= minTokenContains) {
                for (String token : tokens) {
                    if (token.contains(term)) {
                        return term;
                    }
                }
            }
            if (len >= minCompactContains && compact.contains(term)) {
                return term;
            }
        }
        return null;
    }

    private static boolean isDirected(List<String> tokens, Set<String> onlineNames) {
        for (String token : tokens) {
            if (DIRECTED.contains(token)) {
                return true;
            }
            if (onlineNames != null && onlineNames.contains(token)) {
                return true;
            }
        }
        return false;
    }
}
