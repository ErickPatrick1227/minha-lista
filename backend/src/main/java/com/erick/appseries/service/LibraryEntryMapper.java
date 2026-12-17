package com.erick.appseries.service;

import com.erick.appseries.domain.LibraryEntry;
import com.erick.appseries.domain.LibraryStatus;
import com.erick.appseries.domain.MediaType;
import com.erick.appseries.domain.Title;
import com.erick.appseries.dto.Dtos;
import com.erick.appseries.repository.WatchedEpisodeRepository;
import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class LibraryEntryMapper {

    private final WatchedEpisodeRepository watchedEpisodeRepository;

    public LibraryEntryMapper(WatchedEpisodeRepository watchedEpisodeRepository) {
        this.watchedEpisodeRepository = watchedEpisodeRepository;
    }

    public Map<Long, Long> watchedCountsByTitle(Long userId) {
        Map<Long, Long> counts = new HashMap<>();
        for (Object[] row : watchedEpisodeRepository.countGroupedByTitle(userId)) {
            counts.put((Long) row[0], (Long) row[1]);
        }
        return counts;
    }

    public Dtos.LibraryEntryDto toDto(LibraryEntry entry, Map<Long, Long> watchedCounts) {
        Title title = entry.getTitle();
        long watched = watchedCounts.getOrDefault(title.getId(), 0L);
        return toDto(entry, watched);
    }

    public Dtos.LibraryEntryDto toDto(LibraryEntry entry, long watchedEpisodes) {
        Title title = entry.getTitle();
        boolean movie = title.getMediaType() == MediaType.MOVIE;
        long watched = movie
                ? (entry.getStatus() == LibraryStatus.COMPLETED ? 1 : 0)
                : watchedEpisodes;
        long total = movie
                ? 1
                : (title.getNumberOfEpisodes() == null ? 0 : title.getNumberOfEpisodes());
        return new Dtos.LibraryEntryDto(
                entry.getId(),
                title.getTmdbId(),
                title.getMediaType(),
                title.getCategory(),
                title.getName(),
                title.getPosterUrl(),
                title.getReleaseYear(),
                entry.getStatus(),
                entry.getRating(),
                watched,
                total,
                entry.getAddedAt(),
                entry.getUpdatedAt(),
                entry.isFavorite(),
                title.getVoteAverage(),
                title.getRuntimeMinutes());
    }
}
