package com.erick.appseries.repository;
import com.erick.appseries.domain.CustomListItem;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface CustomListItemRepository extends JpaRepository<CustomListItem,Long>{
 List<CustomListItem> findByListIdOrderByCreatedAtAsc(Long listId);
 boolean existsByListIdAndTitleId(Long listId,Long titleId);
 void deleteByListIdAndTitleId(Long listId,Long titleId);
}
