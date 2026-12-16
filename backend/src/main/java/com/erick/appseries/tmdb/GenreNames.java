package com.erick.appseries.tmdb;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/** Nomes em pt-BR para os genre_ids que vêm na busca (o detalhe já traz os nomes). */
public final class GenreNames {

    private static final Map<Integer, String> NAMES = Map.ofEntries(
            Map.entry(12, "Aventura"),
            Map.entry(14, "Fantasia"),
            Map.entry(16, "Animação"),
            Map.entry(18, "Drama"),
            Map.entry(27, "Terror"),
            Map.entry(28, "Ação"),
            Map.entry(35, "Comédia"),
            Map.entry(36, "História"),
            Map.entry(37, "Faroeste"),
            Map.entry(53, "Thriller"),
            Map.entry(80, "Crime"),
            Map.entry(99, "Documentário"),
            Map.entry(878, "Ficção científica"),
            Map.entry(9648, "Mistério"),
            Map.entry(10402, "Música"),
            Map.entry(10749, "Romance"),
            Map.entry(10751, "Família"),
            Map.entry(10752, "Guerra"),
            Map.entry(10759, "Ação e aventura"),
            Map.entry(10762, "Infantil"),
            Map.entry(10763, "Notícias"),
            Map.entry(10764, "Reality"),
            Map.entry(10765, "Sci-Fi e Fantasia"),
            Map.entry(10766, "Novela"),
            Map.entry(10767, "Talk show"),
            Map.entry(10768, "Guerra e política"),
            Map.entry(10770, "Cinema TV"));

    private GenreNames() {
    }

    public static List<String> namesFor(Collection<Integer> genreIds) {
        if (genreIds == null) {
            return List.of();
        }
        return genreIds.stream()
                .map(NAMES::get)
                .filter(name -> name != null)
                .toList();
    }
}
