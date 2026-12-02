package com.tecnocampus.LS2.protube_back.infrastructure.persistence;

import com.tecnocampus.LS2.protube_back.domain.model.SearchQuery;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds the JPQL of a catalog search (US-08). Plain JPQL with LIKE, so it runs the same on H2 (dev, tests) and
 * PostgreSQL (prod).
 *
 * <p>A video matches when every term appears in its title, description, author, category or one of its tags. The
 * relevance is a weighted sum: a term in the title counts more than in a tag, the category or the author, and those
 * more than in the description; the whole query in the title, or as the exact title, adds a bonus. Ties go to the
 * most viewed video, then the oldest id, so pages are stable.
 */
final class VideoSearchQuery {
    static final int EXACT_TITLE = 20;
    static final int PHRASE_IN_TITLE = 10;
    static final int TERM_IN_TITLE = 5;
    static final int TERM_IN_TAG = 3;
    static final int TERM_IN_CATEGORY = 2;
    static final int TERM_IN_AUTHOR = 2;
    static final int TERM_IN_DESCRIPTION = 1;

    /** Escape character for LIKE; '!' instead of '\' because backslashes are read differently by each database. */
    private static final char ESCAPE = '!';

    private final SearchQuery query;
    private final String where;
    private final String score;

    VideoSearchQuery(SearchQuery query) {
        if (query.isEmpty()) {
            throw new IllegalArgumentException("A search needs at least one term");
        }
        this.query = query;
        List<String> matches = new ArrayList<>();
        List<String> points = new ArrayList<>();
        points.add(points("lower(v.title) = :exact", EXACT_TITLE));
        points.add(points(like("v.title", "phrase"), PHRASE_IN_TITLE));
        for (int i = 0; i < query.terms().size(); i++) {
            String term = "t" + i;
            String tag = "exists (select 1 from VideoJpaEntity tv join tv.tags tag where tv.id = v.id and "
                    + like("tag", term) + ")";
            matches.add("(" + String.join(" or ", like("v.title", term), like("v.description", term),
                    like("v.author", term), like("v.category", term), tag) + ")");
            points.add(points(like("v.title", term), TERM_IN_TITLE));
            points.add(points(tag, TERM_IN_TAG));
            points.add(points(like("v.category", term), TERM_IN_CATEGORY));
            points.add(points(like("v.author", term), TERM_IN_AUTHOR));
            points.add(points(like("v.description", term), TERM_IN_DESCRIPTION));
        }
        this.where = " where " + String.join(" and ", matches);
        this.score = String.join(" + ", points);
    }

    Query select(EntityManager entityManager) {
        return bind(entityManager.createQuery("select v from VideoJpaEntity v" + where
                + " order by (" + score + ") desc, v.viewCount desc, v.id asc", VideoJpaEntity.class), true);
    }

    Query count(EntityManager entityManager) {
        return bind(entityManager.createQuery("select count(v) from VideoJpaEntity v" + where, Long.class), false);
    }

    private Query bind(Query jpql, boolean withScore) {
        for (int i = 0; i < query.terms().size(); i++) {
            jpql.setParameter("t" + i, contains(query.terms().get(i)));
        }
        if (withScore) {
            jpql.setParameter("exact", query.text());
            jpql.setParameter("phrase", contains(query.text()));
        }
        return jpql;
    }

    private static String like(String field, String parameter) {
        return "lower(" + field + ") like :" + parameter + " escape '" + ESCAPE + "'";
    }

    private static String points(String condition, int points) {
        return "case when " + condition + " then " + points + " else 0 end";
    }

    /** "%term%" with the LIKE wildcards of the term escaped, so "100%" searches for a literal "100%". */
    static String contains(String term) {
        StringBuilder pattern = new StringBuilder("%");
        for (char c : term.toCharArray()) {
            if (c == '%' || c == '_' || c == ESCAPE) {
                pattern.append(ESCAPE);
            }
            pattern.append(c);
        }
        return pattern.append('%').toString();
    }
}
