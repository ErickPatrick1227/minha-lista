package com.erick.appseries.repository;

import com.erick.appseries.domain.LibraryEntry;
import com.erick.appseries.domain.LibraryStatus;
import com.erick.appseries.domain.Title;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LibraryEntryRepository extends JpaRepository<LibraryEntry, Long> {

    List<LibraryEntry> findByUserIdOrderByUpdatedAtDesc(Long userId);

    List<LibraryEntry> findByUserIdAndStatusOrderByUpdatedAtDesc(Long userId, LibraryStatus status);

    Optional<LibraryEntry> findByIdAndUserId(Long id, Long userId);

    Optional<LibraryEntry> findByUserIdAndTitleId(Long userId, Long titleId);

    boolean existsByUserIdAndTitleId(Long userId, Long titleId);

    @Query("select distinct e.title from LibraryEntry e")
    List<Title> findDistinctTitlesInLibraries();

    @Modifying(flushAutomatically = true)
    void deleteByUserId(Long userId);

    @Query("select e from LibraryEntry e join fetch e.title where e.user.id = :userId order by e.updatedAt desc")
    List<LibraryEntry> findAllWithTitleByUserId(@Param("userId") Long userId);
}
