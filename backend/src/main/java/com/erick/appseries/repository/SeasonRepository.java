package com.erick.appseries.repository;

import com.erick.appseries.domain.Season;
import com.erick.appseries.domain.Title;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SeasonRepository extends JpaRepository<Season, Long> {

    List<Season> findByTitleOrderBySeasonNumberAsc(Title title);

    List<Season> findByTitleIdInOrderBySeasonNumberAsc(Collection<Long> titleIds);

    Optional<Season> findByTitleIdAndSeasonNumber(Long titleId, Integer seasonNumber);
}
