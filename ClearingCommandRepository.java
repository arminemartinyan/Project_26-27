package am.cropmarket.repo;

import am.cropmarket.domain.*;
import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface ClearingCommandRepository extends JpaRepository<ClearingCommand, Long> {
    List<ClearingCommand> findByContributionIdIn(Collection<Long> ids);
}
