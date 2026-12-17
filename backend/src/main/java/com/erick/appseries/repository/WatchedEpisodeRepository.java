package com.erick.appseries.repository;

import com.erick.appseries.domain.WatchedEpisode;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WatchedEpisodeRepository extends JpaRepository<WatchedEpisode, Long> {

    List<WatchedEpisode> findByUserId(Long userId);

    List<WatchedEpisode> findByUserIdAndTitleId(Long userId, Long titleId);

    boolean existsByUserIdAndTitleIdAndSeasonNumberAndEpisodeNumber(
            Long userId, Long titleId, Integer seasonNumber, Integer episodeNumber);

    long countByUserId(Long userId);

    @Query("select w.title.id, count(w) from WatchedEpisode w where w.user.id = :userId and w.seasonNumber > 0 group by w.title.id")
    List<Object[]> countGroupedByTitle(@Param("userId") Long userId);

    @Modifying(flushAutomatically = true)
    void deleteByUserIdAndTitleId(Long userId, Long titleId);

    @Modifying(flushAutomatically = true)
    void deleteByUserIdAndTitleIdAndSeasonNumber(Long userId, Long titleId, Integer seasonNumber);

    @Modifying(flushAutomatically = true)
    void deleteByUserIdAndTitleIdAndSeasonNumberAndEpisodeNumber(
            Long userId, Long titleId, Integer seasonNumber, Integer episodeNumber);

    @Modifying(flushAutomatically = true)
    void deleteByUserId(Long userId);
}
