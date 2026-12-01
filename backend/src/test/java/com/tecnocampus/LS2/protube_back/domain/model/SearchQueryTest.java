package com.tecnocampus.LS2.protube_back.domain.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SearchQueryTest {

    @Test
    void normalizesCaseSpacesAndDuplicates() {
        SearchQuery query = SearchQuery.of("  Rock\tLIVE  rock ");

        assertEquals("rock live", query.text());
        assertEquals(List.of("rock", "live"), query.terms());
        assertFalse(query.isEmpty());
    }

    @Test
    void blankOrMissingQueryIsEmpty() {
        assertTrue(SearchQuery.of(null).isEmpty());
        assertTrue(SearchQuery.of(" \n ").isEmpty());
        assertEquals("", SearchQuery.of("").text());
    }

    @Test
    void cutsLongQueriesInsteadOfFailing() {
        SearchQuery longWord = SearchQuery.of("a".repeat(500));
        SearchQuery manyWords = SearchQuery.of("a b c d e f g h i j k");

        assertEquals(SearchQuery.MAX_LENGTH, longWord.text().length());
        assertEquals(SearchQuery.MAX_TERMS, manyWords.terms().size());
        assertEquals("a b c d e f g h", manyWords.text());
    }
}
