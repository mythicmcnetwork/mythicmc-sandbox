package com.mythicmc.sandboxmc.moderation;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Applied identically to wordlist terms and input, so comparisons line up.
 */
public final class TextNormalizer {

    private TextNormalizer() {
    }

    private static char fold(char c) {
        return switch (c) {
            case '0' -> 'o';
            case '1', '!', '|' -> 'i';
            case '3', '€' -> 'e';
            case '4', '@' -> 'a';
            case '5', '$' -> 's';
            case '7' -> 't';
            case '8' -> 'b';
            case '9' -> 'g';
            case '6' -> 'b';
            default -> Character.isLetter(c) ? c : 0;
        };
    }

    /** Catches "n i g g e r" / "f4ggot". */
    public static String compact(String input) {
        return collapse(lettersOnly(input, false));
    }

    /**
     * Inflection suffixes (EN + ES) so plurals and verb forms hit the same terms ("penises" ->
     * "penis"). Without them a term shorter than its tier's substring threshold only matched as a bare
     * word.
     */
    private static final String[] SUFFIXES = {"ing", "ies", "ers", "es", "ed", "er", "s"};

    /** Short words ("as", "is", "es") are never stripped. */
    private static final int MIN_STEM = 3;

    public static List<String> stems(String token) {
        List<String> forms = new ArrayList<>(3);
        forms.add(token);
        for (String suffix : SUFFIXES) {
            if (!token.endsWith(suffix) || token.length() - suffix.length() < MIN_STEM) {
                continue;
            }
            String stem = token.substring(0, token.length() - suffix.length());
            forms.add(stem);
            if (suffix.equals("ies")) {
                forms.add(stem + "y");
            }
        }
        return forms;
    }

    /**
     * Stems feed equality only, never substring matching, so de-inflecting cannot widen a short term
     * into a false positive.
     */
    public static Set<String> wholeForms(List<String> tokens, List<String> compacts) {
        Set<String> forms = new HashSet<>();
        for (String token : tokens) {
            forms.addAll(stems(token));
        }
        for (String compact : compacts) {
            forms.addAll(stems(compact));
        }
        return forms;
    }

    public static List<String> tokens(String input) {
        String spaced = lettersOnly(input, true);
        List<String> out = new ArrayList<>();
        for (String t : spaced.split(" ")) {
            if (!t.isEmpty()) {
                out.add(collapse(t));
            }
        }
        return out;
    }

    public static String normalizeTerm(String term) {
        return compact(term);
    }

    private static String lettersOnly(String input, boolean keepBoundaries) {
        if (input == null) {
            return "";
        }
        String deaccented = Normalizer.normalize(input, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
        String lower = deaccented.toLowerCase(java.util.Locale.ROOT);
        StringBuilder sb = new StringBuilder(lower.length());
        boolean lastBoundary = false;
        for (int i = 0; i < lower.length(); i++) {
            char folded = fold(lower.charAt(i));
            if (folded != 0) {
                sb.append(folded);
                lastBoundary = false;
            } else if (keepBoundaries && !lastBoundary && sb.length() > 0) {
                sb.append(' ');
                lastBoundary = true;
            }
        }
        return sb.toString().trim();
    }

    /** Wordlist terms are collapsed the same way ("nigger" and the term both become "niger"). */
    private static String collapse(String s) {
        if (s.length() < 2) {
            return s;
        }
        StringBuilder sb = new StringBuilder(s.length());
        char prev = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c != prev) {
                sb.append(c);
                prev = c;
            }
        }
        return sb.toString();
    }
}
