package com.erick.appseries.repository;
import com.erick.appseries.domain.AppNotification;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface AppNotificationRepository extends JpaRepository<AppNotification,Long>{
 List<AppNotification> findByUserIdOrderByCreatedAtDesc(Long userId);
 boolean existsByUserIdAndDedupeKey(Long userId,String dedupeKey);
 Optional<AppNotification> findByIdAndUserId(Long id,Long userId);
 long countByUserIdAndReadFalse(Long userId);
 void deleteByUserId(Long userId);
}
