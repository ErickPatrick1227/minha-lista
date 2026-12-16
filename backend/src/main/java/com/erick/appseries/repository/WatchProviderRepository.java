package com.erick.appseries.repository;

import com.erick.appseries.domain.Title;
import com.erick.appseries.domain.WatchProvider;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;

public interface WatchProviderRepository extends JpaRepository<WatchProvider, Long> {

    List<WatchProvider> findByTitleOrderByDisplayPriorityAsc(Title title);

    @Modifying(flushAutomatically = true)
    void deleteByTitle(Title title);
}
