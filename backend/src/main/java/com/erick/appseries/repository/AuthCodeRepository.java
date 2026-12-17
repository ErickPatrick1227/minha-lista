package com.erick.appseries.repository;

import com.erick.appseries.domain.AuthCode;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuthCodeRepository extends JpaRepository<AuthCode, Long> {
    Optional<AuthCode> findFirstByUserIdAndPurposeOrderByCreatedAtDesc(Long userId, String purpose);
    void deleteByUserIdAndPurpose(Long userId, String purpose);
}
