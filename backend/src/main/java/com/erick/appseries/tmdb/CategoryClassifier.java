package com.erick.appseries.tmdb;

import com.erick.appseries.domain.Category;
import com.erick.appseries.domain.MediaType;
import java.util.Collection;
import org.springframework.stereotype.Component;

@Component
public class CategoryClassifier {

    private static final int ANIMATION_GENRE_ID = 16;

    public Category classify(MediaType mediaType, Collection<Integer> genreIds,
                             String originalLanguage, Collection<String> countries) {
        boolean animation = genreIds != null && genreIds.contains(ANIMATION_GENRE_ID);
        boolean korean = "ko".equals(originalLanguage)
                || (countries != null && countries.contains("KR"));

        if (animation) {
            return Category.ANIME;
        }
        if (mediaType == MediaType.MOVIE) {
            return Category.FILME;
        }
        if (korean) {
            return Category.DORAMA;
        }
        return Category.SERIE;
    }
}
