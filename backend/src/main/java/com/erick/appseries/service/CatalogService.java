package com.erick.appseries.service;

import com.erick.appseries.domain.Category;
import com.erick.appseries.domain.Episode;
import com.erick.appseries.domain.LibraryEntry;
import com.erick.appseries.domain.MediaType;
import com.erick.appseries.domain.Season;
import com.erick.appseries.domain.Title;
import com.erick.appseries.dto.Dtos;
import com.erick.appseries.exception.ApiException;
import com.erick.appseries.exception.TmdbException;
import com.erick.appseries.repository.EpisodeRepository;
import com.erick.appseries.repository.LibraryEntryRepository;
import com.erick.appseries.repository.SeasonRepository;
import com.erick.appseries.repository.TitleRepository;
import com.erick.appseries.repository.WatchedEpisodeRepository;
import com.erick.appseries.tmdb.CategoryClassifier;
import com.erick.appseries.tmdb.GenreNames;
import com.erick.appseries.tmdb.ImageUrls;
import com.erick.appseries.tmdb.TmdbClient;
import com.erick.appseries.tmdb.TmdbModels;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CatalogService {

    private static final Logger log = LoggerFactory.getLogger(CatalogService.class);
    private static final int MAX_SEARCH_RESULTS = 20;
    private static final int MAX_SEARCH_PAGES = 3;

    private final TmdbClient tmdbClient;
    private final TitleCacheService titleCacheService;
    private final CategoryClassifier categoryClassifier;
    private final TitleRepository titleRepository;
    private final SeasonRepository seasonRepository;
    private final EpisodeRepository episodeRepository;
    private final LibraryEntryRepository libraryEntryRepository;
    private final WatchedEpisodeRepository watchedEpisodeRepository;
    private final LibraryEntryMapper libraryEntryMapper;
    private final java.util.concurrent.ConcurrentHashMap<String, CachedExtra> extraCache =
            new java.util.concurrent.ConcurrentHashMap<>();

    private record CachedExtra(TmdbModels.TitleDetail detail, long expiresAt) {}

    private final java.util.concurrent.ConcurrentHashMap<String, CachedSuggestions> suggestionsCache =
            new java.util.concurrent.ConcurrentHashMap<>();

    private record CachedSuggestions(List<Dtos.TitleSummaryDto> items, long expiresAt) {}

    public CatalogService(TmdbClient tmdbClient,
                          TitleCacheService titleCacheService,
                          CategoryClassifier categoryClassifier,
                          TitleRepository titleRepository,
                          SeasonRepository seasonRepository,
                          EpisodeRepository episodeRepository,
                          LibraryEntryRepository libraryEntryRepository,
                          WatchedEpisodeRepository watchedEpisodeRepository,
                          LibraryEntryMapper libraryEntryMapper) {
        this.tmdbClient = tmdbClient;
        this.titleCacheService = titleCacheService;
        this.categoryClassifier = categoryClassifier;
        this.titleRepository = titleRepository;
        this.seasonRepository = seasonRepository;
        this.episodeRepository = episodeRepository;
        this.libraryEntryRepository = libraryEntryRepository;
        this.watchedEpisodeRepository = watchedEpisodeRepository;
        this.libraryEntryMapper = libraryEntryMapper;
    }

    @Transactional(readOnly = true)
    public List<Dtos.TitleSummaryDto> search(String query, Category category) {
        if (query == null || query.isBlank()) {
            throw ApiException.badRequest("Informe um termo de busca.");
        }
        String term = query.trim();
        List<Dtos.TitleSummaryDto> results = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        int maxPages = category == null ? 1 : MAX_SEARCH_PAGES;
        for (String language : List.of("pt-BR", "en-US")) {
            for (int page = 1; page <= maxPages && results.size() < MAX_SEARCH_RESULTS; page++) {
                TmdbModels.SearchResponse response = searchPage(term, category, page, language);
                for (TmdbModels.SearchItem item : response.safeResults()) {
                    Dtos.TitleSummaryDto summary = toSummary(item, category);
                    if (summary != null && seen.add(summary.mediaType() + ":" + summary.tmdbId())) {
                        results.add(summary);
                        if (results.size() >= MAX_SEARCH_RESULTS) {
                            break;
                        }
                    }
                }
                if (response.totalPages() == null || page >= response.totalPages()) {
                    break;
                }
            }
        }
        return results;
    }

    @Transactional(readOnly = true)
    public List<Dtos.TitleSummaryDto> suggestions(Category category) {
        String cacheKey = String.valueOf(category);
        CachedSuggestions cached = suggestionsCache.get(cacheKey);
        if (cached != null && cached.expiresAt() > System.currentTimeMillis()) {
            return cached.items();
        }
        List<Dtos.TitleSummaryDto> results = new ArrayList<>();
        if (category == null) {
            addSummaries(results, tmdbClient.trending("all").safeResults(), null, null);
        } else if (category == Category.FILME) {
            addSummaries(results, tmdbClient.trending("movie").safeResults(), category, MediaType.MOVIE);
        } else if (category == Category.SERIE) {
            addSummaries(results, tmdbClient.trending("tv").safeResults(), category, MediaType.TV);
        } else if (category == Category.ANIME) {
            addSummaries(results, tmdbClient.discoverTv(Map.of(
                    "with_genres", "16", "sort_by", "popularity.desc")).safeResults(), category, MediaType.TV);
            addSummaries(results, tmdbClient.discoverMovie(Map.of(
                    "with_genres", "16", "sort_by", "popularity.desc")).safeResults(), category, MediaType.MOVIE);
        } else if (category == Category.DORAMA) {
            addSummaries(results, tmdbClient.discoverTv(Map.of(
                    "with_origin_country", "KR", "sort_by", "popularity.desc")).safeResults(), category, MediaType.TV);
        }
        List<Dtos.TitleSummaryDto> items = results.stream().limit(MAX_SEARCH_RESULTS).toList();
        suggestionsCache.put(cacheKey,
                new CachedSuggestions(items, System.currentTimeMillis() + 30 * 60_000L));
        return items;
    }

    public List<Dtos.TitleSummaryDto> recommendations(Long userId) {
        var entries = libraryEntryRepository.findByUserIdOrderByUpdatedAtDesc(userId);
        java.util.Set<String> owned = entries.stream()
                .map(e -> e.getTitle().getMediaType() + ":" + e.getTitle().getTmdbId())
                .collect(Collectors.toSet());
        // Parecidos dos títulos mais recentes da biblioteca; sem biblioteca
        // (ou TMDB fora do ar), cai nas sugestões da categoria mais presente.
        List<Dtos.TitleSummaryDto> results = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        entries.stream().limit(3).forEach(entry -> {
            Title seed = entry.getTitle();
            try {
                TmdbModels.TitleDetail detail = seed.getMediaType() == MediaType.MOVIE
                        ? tmdbClient.movieDetail(seed.getTmdbId())
                        : tmdbClient.tvDetail(seed.getTmdbId());
                var fonte = detail.recommendations() != null && !detail.recommendations().safeResults().isEmpty()
                        ? detail.recommendations() : detail.similar();
                if (fonte != null) {
                    List<Dtos.TitleSummaryDto> similar = new ArrayList<>();
                    addSummaries(similar, fonte.safeResults(), null, seed.getMediaType());
                    similar.forEach(item -> {
                        String key = item.mediaType() + ":" + item.tmdbId();
                        if (!owned.contains(key) && seen.add(key)) {
                            results.add(item);
                        }
                    });
                }
            } catch (RuntimeException ignored) {
            }
        });
        if (!results.isEmpty()) {
            return results.stream().limit(MAX_SEARCH_RESULTS).toList();
        }
        Category top = entries.stream().collect(Collectors.groupingBy(
                e -> e.getTitle().getCategory(), Collectors.counting()))
                .entrySet().stream().max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey).orElse(null);
        return suggestions(top).stream()
                .filter(item -> !owned.contains(item.mediaType() + ":" + item.tmdbId())).toList();
    }

    public Dtos.TitleDetailDto detail(Long userId, MediaType mediaType, Long tmdbId) {
        Title title = resolveTitle(tmdbId, mediaType);
        java.util.Map<Integer, Long> watchedBySeason = watchedEpisodeRepository
                .findByUserIdAndTitleId(userId, title.getId()).stream()
                .collect(java.util.stream.Collectors.groupingBy(
                        episode -> episode.getSeasonNumber(), java.util.stream.Collectors.counting()));
        List<Dtos.SeasonSummaryDto> seasons = seasonRepository.findByTitleOrderBySeasonNumberAsc(title).stream()
                .map(season -> new Dtos.SeasonSummaryDto(
                        season.getSeasonNumber(), season.getName(), season.getEpisodeCount(),
                        season.getAirDate(), season.getPosterUrl(),
                        watchedBySeason.getOrDefault(season.getSeasonNumber(), 0L)))
                .toList();
        Dtos.NextEpisodeDto nextEpisode = title.getNextSeasonNumber() == null
                ? null
                : new Dtos.NextEpisodeDto(
                        title.getNextSeasonNumber(), title.getNextEpisodeNumber(),
                        title.getNextEpisodeName(), title.getNextAirDate());
        Dtos.LibraryEntryDto library = libraryEntryRepository.findByUserIdAndTitleId(userId, title.getId())
                .map(entry -> libraryEntryMapper.toDto(entry, libraryEntryMapper.watchedCountsByTitle(userId)))
                .orElse(null);
        List<Dtos.CastDto> cast = List.of();
        String trailerUrl = null;
        List<Dtos.TitleSummaryDto> similar = List.of();
        Dtos.CollectionDto collection = null;
        try {
            TmdbModels.TitleDetail extra = extraDetail(mediaType, tmdbId);
            if (extra.credits() != null) {
                cast = extra.credits().safeCast().stream().limit(12)
                        .map(c -> new Dtos.CastDto(c.name(), c.character(), ImageUrls.poster(c.profilePath())))
                        .toList();
            }
            if (extra.videos() != null) {
                trailerUrl = extra.videos().safeResults().stream()
                        .filter(v -> "YouTube".equals(v.site()) && "Trailer".equals(v.type()))
                        .map(v -> "https://www.youtube.com/watch?v=" + v.key())
                        .findFirst().orElse(null);
            }
            if (mediaType == MediaType.MOVIE && extra.belongsToCollection() != null
                    && extra.belongsToCollection().id() != null) {
                collection = collectionOf(extra.belongsToCollection(), tmdbId);
            }
            var parecidos = extra.recommendations() != null && !extra.recommendations().safeResults().isEmpty()
                    ? extra.recommendations() : extra.similar();
            if (parecidos != null) {
                List<Dtos.TitleSummaryDto> sim = new ArrayList<>();
                addSummaries(sim, parecidos.safeResults(), null, mediaType);
                var daFranquia = collection == null ? java.util.Set.<Long>of()
                        : collection.items().stream().map(Dtos.TitleSummaryDto::tmdbId)
                                .collect(java.util.stream.Collectors.toSet());
                similar = sim.stream()
                        .filter(item -> !daFranquia.contains(item.tmdbId()))
                        .limit(12).toList();
            }
        } catch (RuntimeException ignored) {
        }
        return new Dtos.TitleDetailDto(
                title.getTmdbId(), title.getMediaType(), title.getCategory(), title.getName(),
                title.getOriginalName(), title.getPosterUrl(), title.getBackdropUrl(), title.getOverview(),
                title.getReleaseYear(), title.getVoteAverage(), titleCacheService.readGenres(title),
                title.getStatus(), title.getNumberOfSeasons(), title.getNumberOfEpisodes(),
                title.getRuntimeMinutes(), seasons, nextEpisode,
                titleCacheService.providersDto(title), cast, trailerUrl, similar, collection, library);
    }

    private TmdbModels.TitleDetail extraDetail(MediaType mediaType, Long tmdbId) {
        String key = mediaType + ":" + tmdbId;
        CachedExtra cached = extraCache.get(key);
        if (cached != null && cached.expiresAt() > System.currentTimeMillis()) {
            return cached.detail();
        }
        TmdbModels.TitleDetail detail = mediaType == MediaType.MOVIE
                ? tmdbClient.movieDetail(tmdbId) : tmdbClient.tvDetail(tmdbId);
        extraCache.put(key, new CachedExtra(detail, System.currentTimeMillis() + 30 * 60_000L));
        return detail;
    }

    private Dtos.CollectionDto collectionOf(TmdbModels.CollectionRef ref, Long currentTmdbId) {
        try {
            TmdbModels.CollectionDetail detail = tmdbClient.collection(ref.id());
            List<TmdbModels.SearchItem> parts = new ArrayList<>(detail.safeParts());
            parts.removeIf(part -> currentTmdbId.equals(part.id()));
            parts.sort(java.util.Comparator.comparing(
                    TmdbModels.SearchItem::date,
                    java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder())));
            List<Dtos.TitleSummaryDto> items = new ArrayList<>();
            for (TmdbModels.SearchItem part : parts) {
                Dtos.TitleSummaryDto summary = toSummary(part, null, MediaType.MOVIE);
                if (summary != null) {
                    items.add(summary);
                }
            }
            if (items.isEmpty()) {
                return null;
            }
            String name = detail.name() != null ? detail.name() : ref.name();
            return new Dtos.CollectionDto(name, items);
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    public Dtos.SeasonDetailDto season(Long userId, Long tmdbId, int seasonNumber) {
        Title title = resolveTitle(tmdbId, MediaType.TV);
        Set<Integer> watched = watchedEpisodeRepository.findByUserIdAndTitleId(userId, title.getId()).stream()
                .filter(episode -> episode.getSeasonNumber() == seasonNumber)
                .map(episode -> episode.getEpisodeNumber())
                .collect(Collectors.toSet());
        try {
            TmdbModels.SeasonDetail seasonDetail = tmdbClient.tvSeason(tmdbId, seasonNumber);
            titleCacheService.cacheSeasonEpisodes(title, seasonDetail);
            List<Dtos.EpisodeDto> episodes = seasonDetail.safeEpisodes().stream()
                    .map(item -> new Dtos.EpisodeDto(
                            item.episodeNumber(), item.name(), item.overview(), item.airLocalDate(),
                            item.runtime(), ImageUrls.still(item.stillPath()),
                            watched.contains(item.episodeNumber())))
                    .toList();
            return new Dtos.SeasonDetailDto(seasonNumber, seasonDetail.name(), episodes);
        } catch (TmdbException ex) {
            List<Episode> cached = episodeRepository
                    .findByTitleIdAndSeasonNumberOrderByEpisodeNumberAsc(title.getId(), seasonNumber);
            if (cached.isEmpty()) {
                throw ex;
            }
            log.warn("TMDB indisponível; servindo temporada {} de {} do cache", seasonNumber, tmdbId);
            String seasonName = seasonRepository.findByTitleIdAndSeasonNumber(title.getId(), seasonNumber)
                    .map(Season::getName)
                    .orElse(null);
            List<Dtos.EpisodeDto> episodes = cached.stream()
                    .map(episode -> new Dtos.EpisodeDto(
                            episode.getEpisodeNumber(), episode.getName(), episode.getOverview(),
                            episode.getAirDate(), episode.getRuntimeMinutes(), episode.getStillUrl(),
                            watched.contains(episode.getEpisodeNumber())))
                    .toList();
            return new Dtos.SeasonDetailDto(seasonNumber, seasonName, episodes);
        }
    }

    /**
     * Busca o detalhe no TMDB e atualiza o cache. Se o TMDB estiver fora do ar,
     * usa o cache existente; sem cache, propaga o 502.
     */
    public Title resolveTitle(Long tmdbId, MediaType mediaType) {
        try {
            TmdbModels.TitleDetail detail = mediaType == MediaType.TV
                    ? tmdbClient.tvDetail(tmdbId)
                    : tmdbClient.movieDetail(tmdbId);
            return titleCacheService.upsertFromDetail(detail, mediaType);
        } catch (TmdbException ex) {
            return titleRepository.findByTmdbIdAndMediaType(tmdbId, mediaType)
                    .map(cached -> {
                        log.warn("TMDB indisponível; usando cache de {}/{}", mediaType, tmdbId);
                        return cached;
                    })
                    .orElseThrow(() -> ex);
        }
    }

    public void refreshTitle(Title title) {
        TmdbModels.TitleDetail detail = title.getMediaType() == MediaType.TV
                ? tmdbClient.tvDetail(title.getTmdbId())
                : tmdbClient.movieDetail(title.getTmdbId());
        titleCacheService.upsertFromDetail(detail, title.getMediaType());
    }

    private TmdbModels.SearchResponse searchPage(String term, Category category, int page, String language) {
        if (category == null || category == Category.ANIME) {
            return tmdbClient.searchMulti(term, page, language);
        }
        if (category == Category.FILME) {
            return tmdbClient.searchMovie(term, page, language);
        }
        return tmdbClient.searchTv(term, page, language);
    }

    private void addSummaries(List<Dtos.TitleSummaryDto> results,
                              List<TmdbModels.SearchItem> items,
                              Category category, MediaType fallback) {
        for (TmdbModels.SearchItem item : items) {
            Dtos.TitleSummaryDto summary = toSummary(item, category, fallback);
            if (summary != null && summary.posterUrl() != null) {
                results.add(summary);
            }
        }
    }

    private Dtos.TitleSummaryDto toSummary(TmdbModels.SearchItem item, Category requestedCategory) {
        return toSummary(item, requestedCategory, null);
    }

    private Dtos.TitleSummaryDto toSummary(TmdbModels.SearchItem item, Category requestedCategory,
                                           MediaType fallback) {
        MediaType mediaType = mediaTypeOf(item, requestedCategory, fallback);
        if (mediaType == null || item.id() == null) {
            return null;
        }
        Category category = categoryClassifier.classify(
                mediaType, item.safeGenreIds(), item.originalLanguage(), item.safeOriginCountry());
        boolean matches = requestedCategory == null
                || category == requestedCategory
                || (requestedCategory == Category.FILME && mediaType == MediaType.MOVIE);
        if (!matches) {
            return null;
        }
        return new Dtos.TitleSummaryDto(
                item.id(), mediaType, category, item.displayName(), item.displayOriginalName(),
                ImageUrls.poster(item.posterPath()), ImageUrls.backdrop(item.backdropPath()),
                item.overview(),
                item.date() == null ? null : item.date().getYear(),
                item.voteAverage(),
                GenreNames.namesFor(item.safeGenreIds()));
    }

    private MediaType mediaTypeOf(TmdbModels.SearchItem item, Category requestedCategory,
                                  MediaType fallback) {
        if ("tv".equals(item.mediaType())) {
            return MediaType.TV;
        }
        if ("movie".equals(item.mediaType())) {
            return MediaType.MOVIE;
        }
        if (item.mediaType() != null) {
            return null;
        }
        // search/tv, search/movie e discover não trazem media_type.
        if (fallback != null) {
            return fallback;
        }
        return requestedCategory == Category.FILME ? MediaType.MOVIE : MediaType.TV;
    }
}
