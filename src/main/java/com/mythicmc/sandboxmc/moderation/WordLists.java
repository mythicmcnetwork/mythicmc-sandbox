package com.mythicmc.sandboxmc.moderation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

/**
 * Read from {@code data/wordlists/} under the server root, one term per line. A missing file is an
 * empty list (logged at boot), so a fresh server runs with no filter until the operator adds lists.
 * slurs_* and blocked_* block, profanity_* is log-only.
 */
public final class WordLists {

    private static final Logger LOG = LoggerFactory.getLogger(WordLists.class);
    private static final String[] SLUR_FILES = {"slurs_en.txt", "slurs_es.txt"};
    private static final String[] BLOCKED_FILES = {"blocked_en.txt", "blocked_es.txt"};
    private static final String[] PROFANITY_FILES = {"profanity_en.txt", "profanity_es.txt"};

    private final Set<String> slurs = new HashSet<>();
    private final Set<String> blocked = new HashSet<>();
    private final Set<String> profanity = new HashSet<>();

    private WordLists() {
    }

    public static WordLists load() {
        WordLists lists = new WordLists();
        for (String file : SLUR_FILES) {
            lists.read(file, lists.slurs);
        }
        for (String file : BLOCKED_FILES) {
            lists.read(file, lists.blocked);
        }
        for (String file : PROFANITY_FILES) {
            lists.read(file, lists.profanity);
        }
        LOG.info("Loaded wordlists: {} slur + {} sexual terms (block), {} profanity terms (log-only)",
                lists.slurs.size(), lists.blocked.size(), lists.profanity.size());
        return lists;
    }

    public Set<String> slurs() {
        return slurs;
    }

    public Set<String> blocked() {
        return blocked;
    }

    public Set<String> profanity() {
        return profanity;
    }

    private void read(String file, Set<String> target) {
        java.nio.file.Path path = com.mythicmc.sandboxmc.util.SandboxPaths.data("wordlists", file);
        if (!java.nio.file.Files.exists(path)) {
            LOG.info("No wordlist at {}; that list is empty.", path);
            return;
        }
        try (BufferedReader r = java.nio.file.Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line;
            while ((line = r.readLine()) != null) {
                addTerm(line, target);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read wordlist " + path, e);
        }
    }

    private void addTerm(String raw, Set<String> target) {
        if (raw == null) {
            return;
        }
        String line = raw.trim();
        if (line.isEmpty() || line.startsWith("#")) {
            return;
        }
        String normalized = TextNormalizer.normalizeTerm(line);
        if (normalized.length() >= 2) {
            target.add(normalized);
        }
    }
}
