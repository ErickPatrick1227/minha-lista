package com.erick.appseries.service;

import com.erick.appseries.domain.*;
import com.erick.appseries.dto.Dtos;
import com.erick.appseries.exception.ApiException;
import com.erick.appseries.repository.*;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ExtraService {
    private final LibraryEntryRepository library;
    private final WatchedEpisodeRepository watched;
    private final CustomListRepository lists;
    private final CustomListItemRepository items;
    private final AppNotificationRepository notifications;
    private final UserRepository users;
    private final CatalogService catalog;
    private final LibraryEntryMapper mapper;

    public ExtraService(LibraryEntryRepository library, WatchedEpisodeRepository watched,
            CustomListRepository lists, CustomListItemRepository items,
            AppNotificationRepository notifications, UserRepository users,
            CatalogService catalog, LibraryEntryMapper mapper) {
        this.library = library; this.watched = watched; this.lists = lists; this.items = items;
        this.notifications = notifications; this.users = users; this.catalog = catalog; this.mapper = mapper;
    }

    public List<Dtos.NotificationDto> notifications(Long userId) {
        generate(userId);
        return notifications.findByUserIdOrderByCreatedAtDesc(userId).stream().limit(50)
                .map(n -> new Dtos.NotificationDto(n.getId(),
                        n.getTitle() == null ? null : n.getTitle().getTmdbId(),
                        n.getTitle() == null ? null : n.getTitle().getMediaType(),
                        n.getMessage(), n.isRead(), n.getCreatedAt())).toList();
    }

    public long unread(Long userId) { generate(userId); return notifications.countByUserIdAndReadFalse(userId); }

    public void markRead(Long userId, Long id) {
        notifications.findByIdAndUserId(id, userId).ifPresent(n -> { n.setRead(true); notifications.save(n); });
    }

    public void markAllRead(Long userId) {
        notifications.findByUserIdOrderByCreatedAtDesc(userId).forEach(n -> { n.setRead(true); notifications.save(n); });
    }

    private void generate(Long userId) {
        LocalDate today = LocalDate.now(ZoneId.of("America/Sao_Paulo"));
        User user = users.getReferenceById(userId);
        for (LibraryEntry entry : library.findByUserIdOrderByUpdatedAtDesc(userId)) {
            Title t = entry.getTitle();
            LocalDate date = t.isConfirmedInBrazil() && t.getBrazilReleaseDate() != null
                    ? t.getBrazilReleaseDate() : t.getNextAirDate();
            if (date == null || entry.getStatus() == LibraryStatus.DROPPED) continue;
            if (date.equals(today) || date.equals(today.plusDays(1))) {
                String when = date.equals(today) ? "hoje" : "amanhã";
                String ep = t.getNextSeasonNumber() != null
                        ? " S" + t.getNextSeasonNumber() + "E" + t.getNextEpisodeNumber() : "";
                String platform = t.getPlatformName() != null ? " na " + t.getPlatformName() : "";
                String key = t.getId() + ":" + date + ":" + ep;
                if (!notifications.existsByUserIdAndDedupeKey(userId, key)) {
                    notifications.save(new AppNotification(user, t,
                            t.getName() + ep + " sai " + when + platform + ".", key));
                }
            }
        }
    }

    @Transactional(readOnly = true)
    public List<Dtos.CalendarDto> calendar(Long userId) {
        LocalDate today = LocalDate.now(ZoneId.of("America/Sao_Paulo"));
        return library.findByUserIdOrderByUpdatedAtDesc(userId).stream()
                .map(LibraryEntry::getTitle)
                .filter(t -> {
                    LocalDate d = t.isConfirmedInBrazil() && t.getBrazilReleaseDate() != null
                            ? t.getBrazilReleaseDate() : t.getNextAirDate();
                    return d != null && !d.isBefore(today.minusDays(7)) && d.isBefore(today.plusDays(90));
                })
                .map(t -> new Dtos.CalendarDto(t.getTmdbId(), t.getMediaType(), t.getCategory(), t.getName(),
                        t.getPosterUrl(), t.getNextSeasonNumber(), t.getNextEpisodeNumber(), t.getNextEpisodeName(),
                        t.isConfirmedInBrazil() && t.getBrazilReleaseDate() != null ? t.getBrazilReleaseDate() : t.getNextAirDate(),
                        t.getPlatformName()))
                .sorted(Comparator.comparing(Dtos.CalendarDto::date)).toList();
    }

    @Transactional(readOnly = true)
    public List<Dtos.HistoryDto> history(Long userId) {
        return watched.findByUserId(userId).stream()
                .sorted(Comparator.comparing(WatchedEpisode::getWatchedAt).reversed()).limit(200)
                .map(w -> new Dtos.HistoryDto(w.getTitle().getTmdbId(), w.getTitle().getMediaType(),
                        w.getTitle().getCategory(), w.getTitle().getName(), w.getTitle().getPosterUrl(),
                        w.getSeasonNumber(), w.getEpisodeNumber(), w.getWatchedAt())).toList();
    }

    public List<Dtos.CustomListDto> lists(Long userId) {
        Map<Long, Long> counts = mapper.watchedCountsByTitle(userId);
        Map<Long, LibraryEntry> byTitle = new HashMap<>();
        library.findByUserIdOrderByUpdatedAtDesc(userId).forEach(e -> byTitle.put(e.getTitle().getId(), e));
        return lists.findByUserIdOrderByCreatedAtAsc(userId).stream().map(list ->
                new Dtos.CustomListDto(list.getId(), list.getName(),
                        items.findByListIdOrderByCreatedAtAsc(list.getId()).stream()
                                .map(item -> byTitle.get(item.getTitle().getId()))
                                .filter(Objects::nonNull)
                                .map(e -> mapper.toDto(e, counts)).toList())).toList();
    }

    public Dtos.CustomListDto createList(Long userId, String name) {
        CustomList list = lists.save(new CustomList(users.getReferenceById(userId), name.trim()));
        return new Dtos.CustomListDto(list.getId(), list.getName(), List.of());
    }

    public void deleteList(Long userId, Long listId) {
        lists.delete(lists.findByIdAndUserId(listId, userId)
                .orElseThrow(() -> ApiException.notFound("Lista não encontrada.")));
    }

    public void addToList(Long userId, Long listId, Dtos.AddListItemRequest request) {
        CustomList list = lists.findByIdAndUserId(listId, userId)
                .orElseThrow(() -> ApiException.notFound("Lista não encontrada."));
        Title title = catalog.resolveTitle(request.tmdbId(), request.mediaType());
        if (library.findByUserIdAndTitleId(userId, title.getId()).isEmpty()) {
            library.save(new LibraryEntry(users.getReferenceById(userId), title, LibraryStatus.WANT_TO_WATCH));
        }
        if (!items.existsByListIdAndTitleId(listId, title.getId())) {
            items.save(new CustomListItem(list, title));
        }
    }

    public void removeFromList(Long userId, Long listId, Long tmdbId, MediaType mediaType) {
        lists.findByIdAndUserId(listId, userId)
                .orElseThrow(() -> ApiException.notFound("Lista não encontrada."));
        Title title = catalog.resolveTitle(tmdbId, mediaType);
        items.deleteByListIdAndTitleId(listId, title.getId());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> extraStats(Long userId) {
        Map<String, Long> byMonth = new TreeMap<>();
        watched.findByUserId(userId).forEach(w -> {
            YearMonth ym = YearMonth.from(w.getWatchedAt().atZone(ZoneId.of("America/Sao_Paulo")));
            byMonth.merge(ym.toString(), 1L, Long::sum);
        });
        Map<String, Long> byCategory = new HashMap<>();
        library.findByUserIdOrderByUpdatedAtDesc(userId).forEach(e ->
                byCategory.merge(e.getTitle().getCategory().name(), 1L, Long::sum));
        return Map.of("episodesByMonth", byMonth, "titlesByCategory", byCategory);
    }
}
