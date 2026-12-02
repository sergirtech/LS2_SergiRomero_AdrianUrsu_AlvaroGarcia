package com.tecnocampus.LS2.protube_back.domain.model;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * What the user typed in the search box (US-08), normalized: lower case, words split by spaces, duplicates removed.
 * Never fails: a blank query has no terms (the caller then shows the whole catalog), and an over-long one is cut.
 *
 * @param text  the normalized query, terms joined by single spaces ("" when blank)
 * @param terms the distinct words, in the order they were typed, at most {@link #MAX_TERMS}
 */
public record SearchQuery(String text, List<String> terms) {
    public static final int MAX_LENGTH = 100;
    public static final int MAX_TERMS = 8;

    public SearchQuery {
        terms = List.copyOf(terms);
    }

    public static SearchQuery of(String raw) {
        if (raw == null || raw.isBlank()) {
            return new SearchQuery("", List.of());
        }
        String normalized = raw.strip().toLowerCase(Locale.ROOT);
        if (normalized.length() > MAX_LENGTH) {
            normalized = normalized.substring(0, MAX_LENGTH);
        }
        List<String> terms = Arrays.stream(normalized.split("\\s+"))
                .filter(term -> !term.isEmpty())
                .distinct()
                .limit(MAX_TERMS)
                .toList();
        return new SearchQuery(String.join(" ", terms), terms);
    }

    public boolean isEmpty() {
        return terms.isEmpty();
    }
}
