package com.tecnocampus.LS2.protube_back.infrastructure.persistence;

import com.tecnocampus.LS2.protube_back.application.port.out.VideoRepository;
import com.tecnocampus.LS2.protube_back.domain.model.PageResult;
import com.tecnocampus.LS2.protube_back.domain.model.SearchQuery;
import com.tecnocampus.LS2.protube_back.domain.model.Video;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Search and ranking of the catalog (US-08) through the {@link VideoRepository} port, against embedded H2. */
@DataJpaTest
@Import(VideoPersistenceAdapter.class)
class VideoSearchTest {

    @Autowired
    VideoRepository videoRepository;

    @BeforeEach
    void catalog() {
        save("desc", "Cooking at home", "chef", "A quick guitar lesson in the kitchen", List.of(), null, 50);
        save("title", "Guitar lesson for beginners", "teacher", "Learn chords", List.of(), "Education", 10);
        save("exact", "Guitar", "luthier", "How it is built", List.of(), null, 1);
        save("tag", "Evening session", "band", "Live music", List.of("guitar"), "Music", 5);
        save("author", "Morning show", "guitar hero", "Talk show", List.of(), null, 7);
        save("other", "Football highlights", "sports", "Goals of the week", List.of("football"), "Sports", 900);
    }

    @Test
    void ranksTitleMatchesFirstThenTagsAuthorAndDescription() {
        PageResult<Video> page = search("guitar", 0, 10);

        assertEquals(List.of("exact", "title", "tag", "author", "desc"), keys(page));
        assertEquals(5, page.totalItems());
    }

    @Test
    void everyWordMustMatchSomewhere() {
        assertEquals(List.of("title", "desc"), keys(search("Guitar LESSON", 0, 10)));
        assertEquals(List.of("tag"), keys(search("guitar music", 0, 10)));
        assertEquals(List.of(), keys(search("guitar football", 0, 10)));
    }

    @Test
    void wholePhraseInTheTitleCountsMore() {
        save("phrase", "My lesson: guitar", "x", "guitar lesson guitar lesson", List.of(), null, 0);

        // "Guitar lesson for beginners" has the phrase in its title; "My lesson: guitar" has both words only.
        assertEquals(List.of("title", "phrase", "desc"), keys(search("guitar lesson", 0, 10)));
    }

    @Test
    void tiesGoToTheMostViewedVideo() {
        save("popular", "Football tricks", "a", "", List.of(), null, 1000);
        save("unpopular", "Football fails", "b", "", List.of(), null, 1);

        // "Football highlights" also has the tag: it scores more. The other two tie and go by views.
        assertEquals(List.of("other", "popular", "unpopular"), keys(search("football", 0, 10)));
    }

    @Test
    void paginatesTheRankedResults() {
        PageResult<Video> second = search("guitar", 1, 2);

        assertEquals(List.of("tag", "author"), keys(second));
        assertTrue(second.hasNext());
        assertEquals(List.of(), keys(search("guitar", 9, 2)));
        assertEquals(5, search("guitar", 9, 2).totalItems());
    }

    @Test
    void noMatchIsAnEmptyPage() {
        PageResult<Video> page = search("violin", 0, 10);

        assertEquals(List.of(), page.items());
        assertEquals(0, page.totalItems());
        assertFalse(page.hasNext());
    }

    @Test
    void wildcardsAreSearchedLiterally() {
        save("percent", "Save 100% of it", "x", "", List.of(), null, 0);
        save("underscore", "snake_case tips", "x", "", List.of(), null, 0);

        assertEquals(List.of("percent"), keys(search("100%", 0, 10)));
        assertEquals(List.of("underscore"), keys(search("e_c", 0, 10)));
        assertEquals(List.of("percent"), keys(search("%", 0, 10)));
        assertEquals(List.of(), keys(search("!", 0, 10)));
    }

    @Test
    void anEmptyQueryIsNotASearch() {
        assertThrows(IllegalArgumentException.class, () -> new VideoSearchQuery(SearchQuery.of(" ")));
    }

    private PageResult<Video> search(String text, int page, int size) {
        return videoRepository.search(SearchQuery.of(text), page, size);
    }

    private void save(String key, String title, String author, String description, List<String> tags,
                      String category, long views) {
        videoRepository.save(new Video(null, key, title, author, description, 0, 0, 0, views, 0, Instant.EPOCH,
                null, tags, category));
    }

    private static List<String> keys(PageResult<Video> page) {
        return page.items().stream().map(Video::fileKey).toList();
    }
}
