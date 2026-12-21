package am.cropmarket.repo;

import am.cropmarket.domain.*;
import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface FreshnessPointRepository extends JpaRepository<FreshnessPoint, Long> {
    List<FreshnessPoint> findByCategoryId(Long categoryId);
}
