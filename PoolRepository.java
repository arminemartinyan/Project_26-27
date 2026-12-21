package am.cropmarket.repo;

import am.cropmarket.domain.*;
import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface PoolRepository extends JpaRepository<Pool, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pool p where p.id = :id")
    Optional<Pool> lockById(@Param("id") Long id);

    List<Pool> findByStatus(PoolStatus status);
}
