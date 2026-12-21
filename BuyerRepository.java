package am.cropmarket.repo;

import am.cropmarket.domain.*;
import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface BuyerRepository extends JpaRepository<Buyer, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Buyer b where b.id = :id")
    Optional<Buyer> lockById(@Param("id") Long id);
}
