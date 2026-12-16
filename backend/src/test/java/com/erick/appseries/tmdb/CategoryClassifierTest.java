package com.erick.appseries.tmdb;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.erick.appseries.domain.Category;
import com.erick.appseries.domain.MediaType;
import java.util.List;
import org.junit.jupiter.api.Test;

class CategoryClassifierTest {

    private final CategoryClassifier classifier = new CategoryClassifier();

    @Test
    void filmeComumEhFilme() {
        assertEquals(Category.FILME,
                classifier.classify(MediaType.MOVIE, List.of(28), "en", List.of("US")));
    }

    @Test
    void filmeDeAnimacaoJaponesaEhAnime() {
        assertEquals(Category.ANIME,
                classifier.classify(MediaType.MOVIE, List.of(16, 14), "ja", List.of("JP")));
    }

    @Test
    void filmeDeAnimacaoEhAnime() {
        assertEquals(Category.ANIME,
                classifier.classify(MediaType.MOVIE, List.of(16, 35), "en", List.of("US")));
    }

    @Test
    void tvDeAnimacaoJaponesaEhAnime() {
        assertEquals(Category.ANIME,
                classifier.classify(MediaType.TV, List.of(16, 10765), "ja", List.of("JP")));
    }

    @Test
    void tvDeAnimacaoEhAnime() {
        assertEquals(Category.ANIME,
                classifier.classify(MediaType.TV, List.of(16, 35), "en", List.of("US")));
    }

    @Test
    void tvCoreanaEhDorama() {
        assertEquals(Category.DORAMA,
                classifier.classify(MediaType.TV, List.of(18), "ko", List.of("KR")));
    }

    @Test
    void tvCoreanaDeAnimacaoEhAnime() {
        assertEquals(Category.ANIME,
                classifier.classify(MediaType.TV, List.of(16), "ko", List.of("KR")));
    }

    @Test
    void tvComumEhSerie() {
        assertEquals(Category.SERIE,
                classifier.classify(MediaType.TV, List.of(18, 80), "en", List.of("US")));
    }

    @Test
    void animacaoDeQualquerPaisEhAnime() {
        assertEquals(Category.ANIME,
                classifier.classify(MediaType.TV, List.of(16), "en", List.of("JP")));
    }
}
