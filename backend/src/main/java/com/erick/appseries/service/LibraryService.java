package com.erick.appseries.service;

import com.erick.appseries.domain.LibraryEntry;
import com.erick.appseries.domain.LibraryStatus;
import com.erick.appseries.domain.Season;
import com.erick.appseries.domain.Title;
import com.erick.appseries.domain.User;
import com.erick.appseries.domain.WatchedEpisode;
import com.erick.appseries.dto.Dtos;
import com.erick.appseries.exception.ApiException;
import com.erick.appseries.repository.AppNotificationRepository;
import com.erick.appseries.repository.CustomListRepository;
import com.erick.appseries.repository.EpisodeRepository;
import com.erick.appseries.repository.LibraryEntryRepository;
import com.erick.appseries.repository.SeasonRepository;
import com.erick.appseries.repository.UserRepository;
import com.erick.appseries.repository.WatchedEpisodeRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class LibraryService {

    private final LibraryEntryRepository libraryEntryRepository;
    private final WatchedEpisodeRepository watchedEpisodeRepository;
    private final SeasonRepository seasonRepository;
    private final UserRepository userRepository;
    private final CatalogService catalogService;
    private final LibraryEntryMapper libraryEntryMapper;
    private final CustomListRepository customListRepository;
    private final AppNotificationRepository appNotificationRepository;
    private final EpisodeRepository episodeRepository;

    public LibraryService(LibraryEntryRepository libraryEntryRepository,
                          WatchedEpisodeRepository watchedEpisodeRepository,
                          SeasonRepository seasonRepository,
                          UserRepository userRepository,
                          CatalogService catalogService,
                          LibraryEntryMapper libraryEntryMapper,
                          CustomListRepository customListRepository,
                          AppNotificationRepository appNotificationRepository,
                          EpisodeRepository episodeRepository) {
        this.libraryEntryRepository = libraryEntryRepository;
        this.watchedEpisodeRepository = watchedEpisodeRepository;
        this.seasonRepository = seasonRepository;
        this.userRepository = userRepository;
        this.catalogService = catalogService;
        this.libraryEntryMapper = libraryEntryMapper;
        this.customListRepository = customListRepository;
        this.appNotificationRepository = appNotificationRepository;
        this.episodeRepository = episodeRepository;
    }

    @Transactional(readOnly = true)
    public List<Dtos.LibraryEntryDto> list(Long userId, LibraryStatus status) {
        List<LibraryEntry> entries = status == null
                ? libraryEntryRepository.findByUserIdOrderByUpdatedAtDesc(userId)
                : libraryEntryRepository.findByUserIdAndStatusOrderByUpdatedAtDesc(userId, status);
        Map<Long, Long> watchedCounts = libraryEntryMapper.watchedCountsByTitle(userId);
        return entries.stream()
                .map(entry -> libraryEntryMapper.toDto(entry, watchedCounts))
                .toList();
    }

    public Dtos.LibraryEntryDto add(Long userId, Dtos.CreateLibraryRequest request) {
        Title title = catalogService.resolveTitle(request.tmdbId(), request.mediaType());
        if (libraryEntryRepository.existsByUserIdAndTitleId(userId, title.getId())) {
            throw ApiException.conflict("Esse título já está na sua biblioteca.");
        }
        User user = userRepository.getReferenceById(userId);
        LibraryStatus status = request.status() == null ? LibraryStatus.WANT_TO_WATCH : request.status();
        LibraryEntry entry = libraryEntryRepository.save(new LibraryEntry(user, title, status));
        if (status == LibraryStatus.COMPLETED) {
            entry.setCompletedAt(Instant.now());
            markAllEpisodesWatched(userId, entry);
        }
        return libraryEntryMapper.toDto(entry, libraryEntryMapper.watchedCountsByTitle(userId));
    }

    public Dtos.LibraryEntryDto patch(Long userId, Long entryId, Dtos.PatchLibraryRequest request) {
        if (request == null) {
            throw ApiException.badRequest("Informe o status ou a nota para atualizar.");
        }
        LibraryEntry entry = findEntry(userId, entryId);
        if (request.status() != null) {
            LibraryStatus previous = entry.getStatus();
            entry.setStatus(request.status());
            if (request.status() == LibraryStatus.COMPLETED) {
                if (previous != LibraryStatus.COMPLETED || entry.getCompletedAt() == null) {
                    entry.setCompletedAt(Instant.now());
                }
                markAllEpisodesWatched(userId, entry);
            } else if (previous == LibraryStatus.COMPLETED) {
                entry.setCompletedAt(null);
                watchedEpisodeRepository.deleteByUserIdAndTitleId(userId, entry.getTitle().getId());
            }
        }
        if (request.favorite() != null) {
            entry.setFavorite(request.favorite());
        }
        if (request.rating() != null) {
            int rating = request.rating();
            if (rating < 0 || rating > 5) {
                throw ApiException.badRequest("A nota precisa ser de 1 a 5 (ou 0 para limpar).");
            }
            entry.setRating(rating == 0 ? null : rating);
        }
        entry.touch();
        libraryEntryRepository.save(entry);
        return libraryEntryMapper.toDto(entry, libraryEntryMapper.watchedCountsByTitle(userId));
    }

    private void markAllEpisodesWatched(Long userId, LibraryEntry entry) {
        Title title = catalogService.resolveTitle(entry.getTitle().getTmdbId(), entry.getTitle().getMediaType());
        java.util.Set<String> already = watchedEpisodeRepository.findByUserIdAndTitleId(userId, title.getId()).stream()
                .map(ep -> ep.getSeasonNumber() + ":" + ep.getEpisodeNumber())
                .collect(Collectors.toSet());
        User user = userRepository.getReferenceById(userId);
        for (Season season : seasonRepository.findByTitleIdInOrderBySeasonNumberAsc(List.of(title.getId()))) {
            if (season.getSeasonNumber() == null || season.getSeasonNumber() <= 0) {
                continue;
            }
            int count = season.getEpisodeCount() == null ? 0 : season.getEpisodeCount();
            for (int e = 1; e <= count; e++) {
                if (isFutureEpisode(title, season.getSeasonNumber(), e)) {
                    continue;
                }
                if (!already.contains(season.getSeasonNumber() + ":" + e)) {
                    watchedEpisodeRepository.save(new WatchedEpisode(user, title, season.getSeasonNumber(), e));
                }
            }
        }
    }

    public void delete(Long userId, Long entryId) {
        LibraryEntry entry = findEntry(userId, entryId);
        watchedEpisodeRepository.deleteByUserIdAndTitleId(userId, entry.getTitle().getId());
        libraryEntryRepository.delete(entry);
    }

    public void markEpisodeWatched(Long userId, Long entryId, int seasonNumber, int episodeNumber) {
        validateEpisodeNumbers(seasonNumber, episodeNumber);
        LibraryEntry entry = findEntry(userId, entryId);
        if (isFutureEpisode(entry.getTitle(), seasonNumber, episodeNumber)) {
            throw ApiException.badRequest("Esse episódio ainda não estreou, então não dá para marcar como assistido.");
        }
        Long titleId = entry.getTitle().getId();
        boolean alreadyWatched = watchedEpisodeRepository
                .existsByUserIdAndTitleIdAndSeasonNumberAndEpisodeNumber(
                        userId, titleId, seasonNumber, episodeNumber);
        if (!alreadyWatched) {
            User user = userRepository.getReferenceById(userId);
            watchedEpisodeRepository.save(
                    new WatchedEpisode(user, entry.getTitle(), seasonNumber, episodeNumber));
        }
        syncStatus(userId, entry);
        entry.touch();
        libraryEntryRepository.save(entry);
    }

    public void markWatchedUpTo(Long userId, Long entryId, int seasonNumber, int episodeNumber) {
        validateEpisodeNumbers(seasonNumber, episodeNumber);
        LibraryEntry entry = findEntry(userId, entryId);
        Title title = entry.getTitle();
        catalogService.resolveTitle(title.getTmdbId(), title.getMediaType());
        if (isFutureEpisode(title, seasonNumber, episodeNumber)) {
            throw ApiException.badRequest("Esse episódio ainda não estreou, então não dá para marcar como assistido.");
        }
        java.util.Set<String> already = watchedEpisodeRepository.findByUserIdAndTitleId(userId, title.getId()).stream()
                .map(ep -> ep.getSeasonNumber() + ":" + ep.getEpisodeNumber())
                .collect(Collectors.toSet());
        User user = userRepository.getReferenceById(userId);
        for (int s = 1; s <= seasonNumber; s++) {
            int count = seasonRepository.findByTitleIdAndSeasonNumber(title.getId(), s)
                    .map(season -> season.getEpisodeCount() == null ? 0 : season.getEpisodeCount())
                    .orElse(0);
            int limit = s == seasonNumber ? Math.min(episodeNumber, Math.max(count, episodeNumber)) : count;
            for (int e = 1; e <= limit; e++) {
                if (!already.contains(s + ":" + e) && !isFutureEpisode(title, s, e)) {
                    watchedEpisodeRepository.save(new WatchedEpisode(user, title, s, e));
                }
            }
        }
        syncStatus(userId, entry);
        entry.touch();
        libraryEntryRepository.save(entry);
    }

    public void unmarkEpisodeWatched(Long userId, Long entryId, int seasonNumber, int episodeNumber) {
        validateEpisodeNumbers(seasonNumber, episodeNumber);
        LibraryEntry entry = findEntry(userId, entryId);
        watchedEpisodeRepository.deleteByUserIdAndTitleIdAndSeasonNumberAndEpisodeNumber(
                userId, entry.getTitle().getId(), seasonNumber, episodeNumber);
        syncStatus(userId, entry);
        entry.touch();
        libraryEntryRepository.save(entry);
    }

    public void markSeasonWatched(Long userId, Long entryId, int seasonNumber) {
        if (seasonNumber < 0) {
            throw ApiException.badRequest("Temporada inválida.");
        }
        LibraryEntry entry = findEntry(userId, entryId);
        Title title = entry.getTitle();
        Season season = seasonRepository.findByTitleIdAndSeasonNumber(title.getId(), seasonNumber)
                .orElseGet(() -> {
                    catalogService.resolveTitle(title.getTmdbId(), title.getMediaType());
                    return seasonRepository.findByTitleIdAndSeasonNumber(title.getId(), seasonNumber)
                            .orElseThrow(() -> ApiException.notFound("Temporada não encontrada."));
                });
        int episodeCount = season.getEpisodeCount() == null ? 0 : season.getEpisodeCount();
        Set<Integer> alreadyWatched = watchedEpisodeRepository.findByUserIdAndTitleId(userId, title.getId()).stream()
                .filter(episode -> episode.getSeasonNumber() == seasonNumber)
                .map(WatchedEpisode::getEpisodeNumber)
                .collect(Collectors.toSet());
        User user = userRepository.getReferenceById(userId);
        int markable = 0;
        for (int episodeNumber = 1; episodeNumber <= episodeCount; episodeNumber++) {
            if (isFutureEpisode(title, seasonNumber, episodeNumber)) {
                continue;
            }
            markable++;
            if (!alreadyWatched.contains(episodeNumber)) {
                watchedEpisodeRepository.save(
                        new WatchedEpisode(user, title, seasonNumber, episodeNumber));
            }
        }
        if (episodeCount > 0 && markable == 0) {
            throw ApiException.badRequest("Essa temporada ainda não estreou, então não dá para marcar como assistida.");
        }
        syncStatus(userId, entry);
        entry.touch();
        libraryEntryRepository.save(entry);
    }

    public void unmarkSeasonWatched(Long userId, Long entryId, int seasonNumber) {
        if (seasonNumber < 0) {
            throw ApiException.badRequest("Temporada inválida.");
        }
        LibraryEntry entry = findEntry(userId, entryId);
        watchedEpisodeRepository.deleteByUserIdAndTitleIdAndSeasonNumber(
                userId, entry.getTitle().getId(), seasonNumber);
        syncStatus(userId, entry);
        entry.touch();
        libraryEntryRepository.save(entry);
    }


    // Futuro só quando dá para provar: data do episódio em cache ou próximo
    // episódio conhecido do título. Sem data conhecida, não bloqueia.
    private boolean isFutureEpisode(Title title, int seasonNumber, int episodeNumber) {
        LocalDate today = LocalDate.now(ZoneId.of("America/Sao_Paulo"));
        var cached = episodeRepository.findByTitleIdAndSeasonNumberAndEpisodeNumber(
                title.getId(), seasonNumber, episodeNumber);
        if (cached.isPresent() && cached.get().getAirDate() != null) {
            return cached.get().getAirDate().isAfter(today);
        }
        // Sem data, mas depois do último episódio datado já lançado de uma
        // série em andamento: ainda não estreou (ex.: pausa entre partes).
        if (cached.isPresent() && title.getStatus() != null
                && !title.getStatus().equals("Ended") && !title.getStatus().equals("Canceled")) {
            int lastAired = episodeRepository
                    .findByTitleIdAndSeasonNumberOrderByEpisodeNumberAsc(title.getId(), seasonNumber).stream()
                    .filter(ep -> ep.getAirDate() != null && !ep.getAirDate().isAfter(today))
                    .mapToInt(ep -> ep.getEpisodeNumber() == null ? 0 : ep.getEpisodeNumber())
                    .max().orElse(0);
            if (lastAired > 0 && episodeNumber > lastAired) {
                return true;
            }
        }
        if (title.getNextSeasonNumber() != null && title.getNextEpisodeNumber() != null
                && title.getNextAirDate() != null && title.getNextAirDate().isAfter(today)) {
            return seasonNumber > title.getNextSeasonNumber()
                    || (seasonNumber == title.getNextSeasonNumber()
                            && episodeNumber >= title.getNextEpisodeNumber());
        }
        return false;
    }

    private void syncStatus(Long userId, LibraryEntry entry) {
        long total = seasonRepository.findByTitleIdInOrderBySeasonNumberAsc(List.of(entry.getTitle().getId())).stream()
                .filter(s -> s.getSeasonNumber() != null && s.getSeasonNumber() > 0)
                .mapToLong(s -> s.getEpisodeCount() == null ? 0 : s.getEpisodeCount()).sum();
        long watched = watchedEpisodeRepository.findByUserIdAndTitleId(userId, entry.getTitle().getId()).stream()
                .filter(ep -> ep.getSeasonNumber() != null && ep.getSeasonNumber() > 0).count();
        if (total > 0 && watched >= total) {
            if (entry.getStatus() != LibraryStatus.COMPLETED || entry.getCompletedAt() == null) {
                entry.setCompletedAt(Instant.now());
            }
            entry.setStatus(LibraryStatus.COMPLETED);
        } else if (watched > 0) {
            entry.setStatus(LibraryStatus.WATCHING);
            entry.setCompletedAt(null);
        } else if (entry.getStatus() == LibraryStatus.COMPLETED) {
            entry.setStatus(LibraryStatus.WATCHING);
            entry.setCompletedAt(null);
        }
    }

    public void deleteAllUserData(Long userId, String confirmation) {
        ConfirmationValidator.validate(confirmation);
        watchedEpisodeRepository.deleteByUserId(userId);
        appNotificationRepository.deleteByUserId(userId);
        customListRepository.deleteByUserId(userId);
        libraryEntryRepository.deleteByUserId(userId);
    }

    private LibraryEntry findEntry(Long userId, Long entryId) {
        return libraryEntryRepository.findByIdAndUserId(entryId, userId)
                .orElseThrow(() -> ApiException.notFound("Título não encontrado na sua biblioteca."));
    }

    private void validateEpisodeNumbers(int seasonNumber, int episodeNumber) {
        if (seasonNumber < 0 || episodeNumber < 1) {
            throw ApiException.badRequest("Temporada ou episódio inválido.");
        }
    }
}
