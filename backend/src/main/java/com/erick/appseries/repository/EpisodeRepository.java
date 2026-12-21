package com.erick.appseries.repository;

import com.erick.appseries.domain.Episode;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EpisodeRepository extends JpaRepository<Episode, Long> {

    List<Episode> findByTitleIdAndSeasonNumberOrderByEpisodeNumberAsc(Long titleId, Integer seasonNumber);

    List<Episode> findByTitleIdIn(Collection<Long> titleIds);

    java.util.Optional<Episode> findByTitleIdAndSeasonNumberAndEpisodeNumber(
            Long titleId, Integer seasonNumber, Integer episodeNumber);
}
