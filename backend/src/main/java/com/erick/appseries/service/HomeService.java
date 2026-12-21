package com.erick.appseries.service;

import com.erick.appseries.domain.Episode;
import com.erick.appseries.domain.LibraryEntry;
import com.erick.appseries.domain.LibraryStatus;
import com.erick.appseries.domain.MediaType;
import com.erick.appseries.domain.Season;
import com.erick.appseries.domain.Title;
import com.erick.appseries.domain.WatchedEpisode;
import com.erick.appseries.dto.Dtos;
import com.erick.appseries.repository.EpisodeRepository;
import com.erick.appseries.repository.LibraryEntryRepository;
import com.erick.appseries.repository.SeasonRepository;
import com.erick.appseries.repository.WatchedEpisodeRepository;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class HomeService {

    private static final ZoneId BRAZIL_ZONE = ZoneId.of("America/Sao_Paulo");

    private final LibraryEntryRepository libraryEntryRepository;
    private final WatchedEpisodeRepository watchedEpisodeRepository;
    private final SeasonRepository seasonRepository;
    private final EpisodeRepository episodeRepository;
    private final LibraryEntryMapper libraryEntryMapper;

    public HomeService(LibraryEntryRepository libraryEntryRepository,
                       WatchedEpisodeRepository watchedEpisodeRepository,
                       SeasonRepository seasonRepository,
                       EpisodeRepository episodeRepository,
                       LibraryEntryMapper libraryEntryMapper) {
        this.libraryEntryRepository = libraryEntryRepository;
        this.watchedEpisodeRepository = watchedEpisodeRepository;
        this.seasonRepository = seasonRepository;
        this.episodeRepository = episodeRepository;
        this.libraryEntryMapper = libraryEntryMapper;
    }

    public List<Dtos.ContinueWatchingDto> continueWatching(Long userId) {
        List<LibraryEntry> entries = libraryEntryRepository
                .findByUserIdAndStatusOrderByUpdatedAtDesc(userId, LibraryStatus.WATCHING);
        Map<Long, List<Season>> seasonsByTitle = seasonsByTitle(entries);
        Map<Long, Set<String>> watchedByTitle = watchedKeysByTitle(userId);

        List<Dtos.ContinueWatchingDto> result = new ArrayList<>();
        for (LibraryEntry entry : entries) {
            Title title = entry.getTitle();
            if (title.getMediaType() != MediaType.TV) {
                continue;
            }
            Set<String> watched = watchedByTitle.getOrDefault(title.getId(), Set.of());
            long totalEpisodes = 0;
            long watchedEpisodes = 0;
            Integer nextSeason = null;
            Integer nextEpisode = null;
            for (Season season : seasonsByTitle.getOrDefault(title.getId(), List.of())) {
                // Temporada 0 são especiais: fora do progresso e do "continuar assistindo".
                if (season.getSeasonNumber() == null || season.getSeasonNumber() == 0) {
                    continue;
                }
                int episodeCount = season.getEpisodeCount() == null ? 0 : season.getEpisodeCount();
                totalEpisodes += episodeCount;
                for (int episode = 1; episode <= episodeCount; episode++) {
                    if (watched.contains(key(season.getSeasonNumber(), episode))) {
                        watchedEpisodes++;
                    } else if (nextSeason == null) {
                        nextSeason = season.getSeasonNumber();
                        nextEpisode = episode;
                    }
                }
            }
            if (nextSeason == null) {
                continue;
            }
            // Próximo episódio ainda não estreou: não oferece para marcar.
            if (title.getNextSeasonNumber() != null && title.getNextEpisodeNumber() != null
                    && title.getNextAirDate() != null
                    && title.getNextAirDate().isAfter(LocalDate.now(BRAZIL_ZONE))
                    && (nextSeason > title.getNextSeasonNumber()
                            || (nextSeason.equals(title.getNextSeasonNumber())
                                    && nextEpisode >= title.getNextEpisodeNumber()))) {
                continue;
            }
            int progress = totalEpisodes == 0
                    ? 0
                    : (int) Math.min(100, Math.round(watchedEpisodes * 100.0 / totalEpisodes));
            result.add(new Dtos.ContinueWatchingDto(
                    entry.getId(), title.getTmdbId(), title.getMediaType(), title.getCategory(),
                    title.getName(), title.getPosterUrl(), nextSeason, nextEpisode,
                    watchedEpisodes, totalEpisodes, progress));
        }
        return result;
    }

    public List<Dtos.UpcomingDto> upcoming(Long userId) {
        LocalDate today = LocalDate.now(BRAZIL_ZONE);
        List<LibraryEntry> entries = libraryEntryRepository.findAllWithTitleByUserId(userId);
        Map<Long, List<Season>> seasonsByTitle = seasonsByTitle(entries);

        List<Dtos.UpcomingDto> result = new ArrayList<>();
        for (LibraryEntry entry : entries) {
            if (entry.getStatus() == LibraryStatus.DROPPED) {
                continue;
            }
            Title title = entry.getTitle();
            if (title.getMediaType() == MediaType.MOVIE) {
                if (entry.getStatus() == LibraryStatus.COMPLETED) {
                    continue;
                }
                Dtos.UpcomingDto dto = upcomingMovie(entry, title, today);
                if (dto != null) {
                    result.add(dto);
                }
            } else {
                Dtos.UpcomingDto dto = upcomingTv(
                        entry, title, seasonsByTitle.getOrDefault(title.getId(), List.of()), today);
                if (dto != null) {
                    result.add(dto);
                }
            }
        }
        result.sort(Comparator
                .comparing((Dtos.UpcomingDto dto) -> !dto.confirmedInBrazil())
                .thenComparing(Dtos.UpcomingDto::brazilReleaseDate,
                        Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(Dtos.UpcomingDto::name, Comparator.nullsLast(Comparator.naturalOrder())));
        return result;
    }

    public Dtos.StatsDto stats(Long userId) {
        List<LibraryEntry> entries = libraryEntryRepository.findAllWithTitleByUserId(userId);
        List<WatchedEpisode> watched = watchedEpisodeRepository.findByUserId(userId);

        Map<LibraryStatus, Long> counts = new EnumMap<>(LibraryStatus.class);
        for (LibraryStatus status : LibraryStatus.values()) {
            counts.put(status, 0L);
        }
        long watchedMovies = 0;
        long totalMinutes = 0;
        Map<Long, Title> titlesById = new HashMap<>();
        for (LibraryEntry entry : entries) {
            counts.merge(entry.getStatus(), 1L, Long::sum);
            titlesById.put(entry.getTitle().getId(), entry.getTitle());
            if (entry.getTitle().getMediaType() == MediaType.MOVIE
                    && entry.getStatus() == LibraryStatus.COMPLETED) {
                watchedMovies++;
                if (entry.getTitle().getRuntimeMinutes() != null) {
                    totalMinutes += entry.getTitle().getRuntimeMinutes();
                }
            }
        }

        Map<String, Integer> episodeRuntimes = new HashMap<>();
        if (!titlesById.isEmpty()) {
            for (Episode episode : episodeRepository.findByTitleIdIn(titlesById.keySet())) {
                if (episode.getRuntimeMinutes() != null) {
                    episodeRuntimes.put(
                            episode.getTitle().getId() + ":" + key(episode.getSeasonNumber(), episode.getEpisodeNumber()),
                            episode.getRuntimeMinutes());
                }
            }
        }
        for (WatchedEpisode episode : watched) {
            Integer runtime = episodeRuntimes.get(
                    episode.getTitle().getId() + ":" + key(episode.getSeasonNumber(), episode.getEpisodeNumber()));
            if (runtime == null) {
                Title title = titlesById.get(episode.getTitle().getId());
                runtime = title == null ? null : title.getRuntimeMinutes();
            }
            if (runtime != null) {
                totalMinutes += runtime;
            }
        }

        Map<String, Long> byStatus = new LinkedHashMap<>();
        counts.forEach((status, count) -> byStatus.put(status.name(), count));
        return new Dtos.StatsDto(
                watched.size(),
                watchedMovies,
                totalMinutes,
                entries.size(),
                counts.get(LibraryStatus.COMPLETED),
                byStatus);
    }

    public String exportCsv(Long userId) {
        List<LibraryEntry> entries = libraryEntryRepository.findAllWithTitleByUserId(userId);
        Map<Long, Long> watchedCounts = libraryEntryMapper.watchedCountsByTitle(userId);
        StringBuilder csv = new StringBuilder();
        csv.append('\uFEFF');
        csv.append("titulo,categoria,tipo,status,nota,episodios_assistidos,total_episodios,ano,tmdb_id,adicionado_em\n");
        for (LibraryEntry entry : entries) {
            Dtos.LibraryEntryDto dto = libraryEntryMapper.toDto(entry, watchedCounts);
            csv.append(csvField(dto.name())).append(',')
                    .append(csvField(dto.category() == null ? null : dto.category().name())).append(',')
                    .append(csvField(dto.mediaType() == null ? null : dto.mediaType().name())).append(',')
                    .append(csvField(dto.status() == null ? null : dto.status().name())).append(',')
                    .append(dto.rating() == null ? "" : dto.rating()).append(',')
                    .append(dto.watchedEpisodes()).append(',')
                    .append(dto.totalEpisodes()).append(',')
                    .append(dto.year() == null ? "" : dto.year()).append(',')
                    .append(dto.tmdbId()).append(',')
                    .append(csvField(dto.addedAt() == null ? null : dto.addedAt().toString()))
                    .append('\n');
        }
        return csv.toString();
    }

    private Dtos.UpcomingDto upcomingMovie(LibraryEntry entry, Title title, LocalDate today) {
        boolean confirmedFuture = title.isConfirmedInBrazil()
                && title.getBrazilReleaseDate() != null
                && !title.getBrazilReleaseDate().isBefore(today);
        if (confirmedFuture) {
            return new Dtos.UpcomingDto(
                    entry.getId(), title.getTmdbId(), title.getMediaType(), title.getCategory(),
                    title.getName(), title.getPosterUrl(), null, null, null,
                    title.getBrazilReleaseDate(), true, title.getPlatformName(), title.getPlatformLogoUrl());
        }
        // Estreia futura lá fora sem data brasileira: entra como "Em breve", sem data.
        if (title.getReleaseDate() != null && title.getReleaseDate().isAfter(today)) {
            return new Dtos.UpcomingDto(
                    entry.getId(), title.getTmdbId(), title.getMediaType(), title.getCategory(),
                    title.getName(), title.getPosterUrl(), null, null, null,
                    null, false, null, null);
        }
        return null;
    }

    private Dtos.UpcomingDto upcomingTv(LibraryEntry entry, Title title, List<Season> seasons, LocalDate today) {
        boolean hasNextEpisode = title.getNextSeasonNumber() != null;
        boolean nextEpisodeFuture = title.getNextAirDate() == null
                || !title.getNextAirDate().isBefore(today);
        if (hasNextEpisode && nextEpisodeFuture) {
            boolean confirmed = title.isConfirmedInBrazil()
                    && title.getBrazilReleaseDate() != null
                    && !title.getBrazilReleaseDate().isBefore(today);
            return new Dtos.UpcomingDto(
                    entry.getId(), title.getTmdbId(), title.getMediaType(), title.getCategory(),
                    title.getName(), title.getPosterUrl(),
                    title.getNextSeasonNumber(), title.getNextEpisodeNumber(), title.getNextEpisodeName(),
                    confirmed ? title.getBrazilReleaseDate() : null,
                    confirmed,
                    confirmed ? title.getPlatformName() : null,
                    confirmed ? title.getPlatformLogoUrl() : null);
        }
        // Temporada anunciada sem próximo episódio conhecido: "Em breve", sem data brasileira.
        for (Season season : seasons) {
            if (season.getSeasonNumber() == null || season.getSeasonNumber() == 0) {
                continue;
            }
            boolean announcedWithoutDate = season.getAirDate() == null
                    && (season.getEpisodeCount() == null || season.getEpisodeCount() == 0);
            boolean futureSeason = season.getAirDate() != null && season.getAirDate().isAfter(today);
            if (announcedWithoutDate || futureSeason) {
                return new Dtos.UpcomingDto(
                        entry.getId(), title.getTmdbId(), title.getMediaType(), title.getCategory(),
                        title.getName(), title.getPosterUrl(),
                        season.getSeasonNumber(), 1, null,
                        null, false, null, null);
            }
        }
        // Série em andamento sem data do próximo episódio: aparece como
        // "Em breve" sem contagem, em vez de sumir da tela.
        String status = title.getStatus() == null ? "" : title.getStatus();
        if (entry.getStatus() != LibraryStatus.COMPLETED
                && (status.contains("Returning") || status.contains("In Production")
                        || status.contains("Planned") || status.contains("Pilot"))) {
            Integer lastSeason = seasons.stream()
                    .map(Season::getSeasonNumber)
                    .filter(n -> n != null && n > 0)
                    .max(Integer::compareTo).orElse(null);
            return new Dtos.UpcomingDto(
                    entry.getId(), title.getTmdbId(), title.getMediaType(), title.getCategory(),
                    title.getName(), title.getPosterUrl(),
                    lastSeason, null, null,
                    null, false, null, null);
        }
        return null;
    }

    private Map<Long, List<Season>> seasonsByTitle(List<LibraryEntry> entries) {
        List<Long> titleIds = entries.stream()
                .map(entry -> entry.getTitle().getId())
                .distinct()
                .toList();
        Map<Long, List<Season>> grouped = new HashMap<>();
        if (titleIds.isEmpty()) {
            return grouped;
        }
        for (Season season : seasonRepository.findByTitleIdInOrderBySeasonNumberAsc(titleIds)) {
            grouped.computeIfAbsent(season.getTitle().getId(), key -> new ArrayList<>()).add(season);
        }
        return grouped;
    }

    private Map<Long, Set<String>> watchedKeysByTitle(Long userId) {
        Map<Long, Set<String>> grouped = new HashMap<>();
        for (WatchedEpisode episode : watchedEpisodeRepository.findByUserId(userId)) {
            grouped.computeIfAbsent(episode.getTitle().getId(), key -> new HashSet<>())
                    .add(key(episode.getSeasonNumber(), episode.getEpisodeNumber()));
        }
        return grouped;
    }

    private String key(Integer seasonNumber, Integer episodeNumber) {
        return seasonNumber + ":" + episodeNumber;
    }

    private String csvField(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
