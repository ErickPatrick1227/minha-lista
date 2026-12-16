package com.erick.appseries.service;

import com.erick.appseries.domain.Episode;
import com.erick.appseries.domain.MediaType;
import com.erick.appseries.domain.ProviderType;
import com.erick.appseries.domain.Season;
import com.erick.appseries.domain.Title;
import com.erick.appseries.domain.WatchProvider;
import com.erick.appseries.dto.Dtos;
import com.erick.appseries.repository.EpisodeRepository;
import com.erick.appseries.repository.SeasonRepository;
import com.erick.appseries.repository.TitleRepository;
import com.erick.appseries.repository.WatchProviderRepository;
import com.erick.appseries.tmdb.BrazilReleaseResolver;
import com.erick.appseries.tmdb.CategoryClassifier;
import com.erick.appseries.tmdb.ImageUrls;
import com.erick.appseries.tmdb.TmdbModels;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TitleCacheService {

    private static final ZoneId BRAZIL_ZONE = ZoneId.of("America/Sao_Paulo");

    private final TitleRepository titleRepository;
    private final SeasonRepository seasonRepository;
    private final EpisodeRepository episodeRepository;
    private final WatchProviderRepository watchProviderRepository;
    private final CategoryClassifier categoryClassifier;
    private final BrazilReleaseResolver brazilReleaseResolver;
    private final ObjectMapper objectMapper;

    public TitleCacheService(TitleRepository titleRepository,
                             SeasonRepository seasonRepository,
                             EpisodeRepository episodeRepository,
                             WatchProviderRepository watchProviderRepository,
                             CategoryClassifier categoryClassifier,
                             BrazilReleaseResolver brazilReleaseResolver,
                             ObjectMapper objectMapper) {
        this.titleRepository = titleRepository;
        this.seasonRepository = seasonRepository;
        this.episodeRepository = episodeRepository;
        this.watchProviderRepository = watchProviderRepository;
        this.categoryClassifier = categoryClassifier;
        this.brazilReleaseResolver = brazilReleaseResolver;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public Title upsertFromDetail(TmdbModels.TitleDetail detail, MediaType mediaType) {
        Title title = titleRepository.findByTmdbIdAndMediaType(detail.id(), mediaType)
                .orElseGet(() -> new Title(detail.id(), mediaType));

        List<Integer> genreIds = detail.safeGenres().stream().map(TmdbModels.Genre::id).toList();
        title.setCategory(categoryClassifier.classify(
                mediaType, genreIds, detail.originalLanguage(), detail.countries()));
        title.setName(detail.displayName());
        title.setOriginalName(detail.displayOriginalName());
        title.setPosterUrl(ImageUrls.poster(detail.posterPath()));
        title.setBackdropUrl(ImageUrls.backdrop(detail.backdropPath()));
        title.setOverview(detail.overview());
        LocalDate releaseDate = detail.date();
        title.setReleaseDate(releaseDate);
        title.setReleaseYear(releaseDate == null ? null : releaseDate.getYear());
        title.setVoteAverage(detail.voteAverage());
        title.setGenresJson(writeGenres(detail.safeGenres().stream()
                .map(TmdbModels.Genre::name)
                .filter(name -> name != null)
                .toList()));
        title.setStatus(detail.status());
        title.setNumberOfSeasons(detail.numberOfSeasons());
        title.setNumberOfEpisodes(detail.numberOfEpisodes());
        title.setRuntimeMinutes(detail.runtimeMinutes(mediaType == MediaType.MOVIE));

        if (detail.nextEpisodeToAir() != null) {
            title.setNextSeasonNumber(detail.nextEpisodeToAir().seasonNumber());
            title.setNextEpisodeNumber(detail.nextEpisodeToAir().episodeNumber());
            title.setNextEpisodeName(detail.nextEpisodeToAir().name());
            title.setNextAirDate(detail.nextEpisodeToAir().airLocalDate());
        } else {
            title.setNextSeasonNumber(null);
            title.setNextEpisodeNumber(null);
            title.setNextEpisodeName(null);
            title.setNextAirDate(null);
        }

        TmdbModels.ProviderRegion br = detail.brazilProviders();
        title.setProvidersLink(br == null ? null : br.link());
        applyBrazilRelease(title, detail, mediaType, br);
        title.setLastRefreshedAt(Instant.now());

        Title saved = titleRepository.save(title);
        upsertSeasons(saved, detail.safeSeasons());
        replaceProviders(saved, br);
        return saved;
    }

    @Transactional
    public void cacheSeasonEpisodes(Title title, TmdbModels.SeasonDetail seasonDetail) {
        Map<Integer, Episode> existing = new HashMap<>();
        for (Episode episode : episodeRepository
                .findByTitleIdAndSeasonNumberOrderByEpisodeNumberAsc(title.getId(), seasonDetail.seasonNumber())) {
            existing.put(episode.getEpisodeNumber(), episode);
        }
        List<Episode> toSave = new ArrayList<>();
        for (TmdbModels.EpisodeItem item : seasonDetail.safeEpisodes()) {
            if (item.episodeNumber() == null) {
                continue;
            }
            Episode episode = existing.getOrDefault(
                    item.episodeNumber(),
                    new Episode(title, seasonDetail.seasonNumber(), item.episodeNumber()));
            episode.setName(item.name());
            episode.setOverview(item.overview());
            episode.setAirDate(item.airLocalDate());
            episode.setRuntimeMinutes(item.runtime());
            episode.setStillUrl(ImageUrls.still(item.stillPath()));
            toSave.add(episode);
        }
        episodeRepository.saveAll(toSave);
    }

    @Transactional(readOnly = true)
    public Dtos.ProvidersDto providersDto(Title title) {
        Map<ProviderType, List<Dtos.ProviderDto>> grouped = new HashMap<>();
        for (WatchProvider provider : watchProviderRepository.findByTitleOrderByDisplayPriorityAsc(title)) {
            grouped.computeIfAbsent(provider.getProviderType(), key -> new ArrayList<>())
                    .add(new Dtos.ProviderDto(provider.getProviderName(), provider.getLogoUrl()));
        }
        return new Dtos.ProvidersDto(
                title.getProvidersLink(),
                grouped.getOrDefault(ProviderType.FLATRATE, List.of()),
                grouped.getOrDefault(ProviderType.RENT, List.of()),
                grouped.getOrDefault(ProviderType.BUY, List.of()),
                grouped.getOrDefault(ProviderType.FREE, List.of()),
                grouped.getOrDefault(ProviderType.ADS, List.of()));
    }

    public List<String> readGenres(Title title) {
        if (title.getGenresJson() == null || title.getGenresJson().isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(title.getGenresJson(), new TypeReference<List<String>>() {
            });
        } catch (JsonProcessingException ex) {
            return List.of();
        }
    }

    private void applyBrazilRelease(Title title, TmdbModels.TitleDetail detail,
                                    MediaType mediaType, TmdbModels.ProviderRegion br) {
        LocalDate today = LocalDate.now(BRAZIL_ZONE);
        BrazilReleaseResolver.BrazilRelease release;
        if (mediaType == MediaType.TV) {
            LocalDate nextAirDate = detail.nextEpisodeToAir() == null
                    ? null
                    : detail.nextEpisodeToAir().airLocalDate();
            release = brazilReleaseResolver.resolveTv(
                    nextAirDate, providerInfos(br == null ? List.of() : br.safeFlatrate()), today);
        } else {
            List<BrazilReleaseResolver.ReleaseEntry> entries = detail.brazilReleaseDates().stream()
                    .map(entry -> new BrazilReleaseResolver.ReleaseEntry(entry.type(), entry.localDate()))
                    .toList();
            release = brazilReleaseResolver.resolveMovie(
                    entries,
                    providerInfos(br == null ? List.of() : br.safeFlatrate()),
                    providerInfos(br == null ? List.of() : br.safeRent()),
                    providerInfos(br == null ? List.of() : br.safeBuy()),
                    today);
        }
        title.setConfirmedInBrazil(release.confirmedInBrazil());
        title.setBrazilReleaseDate(release.brazilReleaseDate());
        title.setPlatformName(release.platformName());
        title.setPlatformLogoUrl(release.platformLogoUrl());
    }

    private List<BrazilReleaseResolver.ProviderInfo> providerInfos(List<TmdbModels.ProviderItem> items) {
        return items.stream()
                .filter(item -> item.providerName() != null)
                .map(item -> new BrazilReleaseResolver.ProviderInfo(
                        item.providerName(), ImageUrls.logo(item.logoPath())))
                .toList();
    }

    private void upsertSeasons(Title title, List<TmdbModels.SeasonSummary> summaries) {
        Map<Integer, Season> existing = new HashMap<>();
        for (Season season : seasonRepository.findByTitleOrderBySeasonNumberAsc(title)) {
            existing.put(season.getSeasonNumber(), season);
        }
        Set<Integer> seen = new HashSet<>();
        List<Season> toSave = new ArrayList<>();
        for (TmdbModels.SeasonSummary summary : summaries) {
            if (summary.seasonNumber() == null) {
                continue;
            }
            seen.add(summary.seasonNumber());
            Season season = existing.getOrDefault(summary.seasonNumber(), new Season(title, summary.seasonNumber()));
            season.setName(summary.name());
            season.setEpisodeCount(summary.episodeCount());
            season.setAirDate(summary.airLocalDate());
            season.setPosterUrl(ImageUrls.poster(summary.posterPath()));
            toSave.add(season);
        }
        seasonRepository.saveAll(toSave);
        List<Season> removed = existing.values().stream()
                .filter(season -> !seen.contains(season.getSeasonNumber()))
                .toList();
        if (!removed.isEmpty()) {
            seasonRepository.deleteAll(removed);
        }
    }

    private void replaceProviders(Title title, TmdbModels.ProviderRegion br) {
        watchProviderRepository.deleteByTitle(title);
        if (br == null) {
            return;
        }
        List<WatchProvider> providers = new ArrayList<>();
        addProviders(providers, title, ProviderType.FLATRATE, br.safeFlatrate());
        addProviders(providers, title, ProviderType.RENT, br.safeRent());
        addProviders(providers, title, ProviderType.BUY, br.safeBuy());
        addProviders(providers, title, ProviderType.FREE, br.safeFree());
        addProviders(providers, title, ProviderType.ADS, br.safeAds());
        watchProviderRepository.saveAll(providers);
    }

    private void addProviders(List<WatchProvider> target, Title title, ProviderType type,
                              List<TmdbModels.ProviderItem> items) {
        for (TmdbModels.ProviderItem item : items) {
            if (item.providerName() == null) {
                continue;
            }
            target.add(new WatchProvider(
                    title, type, item.providerName(),
                    ImageUrls.logo(item.logoPath()), item.displayPriority()));
        }
    }

    private String writeGenres(List<String> genres) {
        try {
            return objectMapper.writeValueAsString(genres);
        } catch (JsonProcessingException ex) {
            return "[]";
        }
    }
}
