package com.erick.appseries.repository;
import com.erick.appseries.domain.CustomList;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface CustomListRepository extends JpaRepository<CustomList,Long>{
 List<CustomList> findByUserIdOrderByCreatedAtAsc(Long userId);
 Optional<CustomList> findByIdAndUserId(Long id,Long userId);
 void deleteByUserId(Long userId);
}
