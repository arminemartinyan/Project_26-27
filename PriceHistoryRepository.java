package am.cropmarket.repo;

import am.cropmarket.domain.*;
import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface PriceHistoryRepository extends JpaRepository<PriceHistory, Long> {
    List<PriceHistory> findByPoolIdOrderById(Long poolId);
    Optional<PriceHistory> findFirstByPoolIdOrderByIdDesc(Long poolId);
}
