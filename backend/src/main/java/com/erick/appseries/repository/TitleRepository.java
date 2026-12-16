package com.erick.appseries.repository;

import com.erick.appseries.domain.MediaType;
import com.erick.appseries.domain.Title;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TitleRepository extends JpaRepository<Title, Long> {

    Optional<Title> findByTmdbIdAndMediaType(Long tmdbId, MediaType mediaType);
}
