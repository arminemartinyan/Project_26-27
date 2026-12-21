package am.cropmarket.worker;

import am.cropmarket.domain.PoolStatus;
import am.cropmarket.repo.PoolRepository;
import am.cropmarket.service.ContractService;
import java.time.LocalDate;
import java.time.ZoneId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Polls the database, so pending work survives an application restart. */
@Component
public class ContractWorker {
    private static final Logger log = LoggerFactory.getLogger(ContractWorker.class);
    private final PoolRepository pools;
    private final ContractService contracts;

    public ContractWorker(PoolRepository pools, ContractService contracts) {
        this.pools = pools;
        this.contracts = contracts;
    }

    @Scheduled(fixedDelayString = "${market.worker-delay-ms}")
    public void run() {
        pools.findByStatus(PoolStatus.TARGET_REACHED).forEach(p -> safely(p.id, () -> contracts.execute(p.id)));
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Yerevan"));
        pools.findByStatus(PoolStatus.OPEN).stream()
                .filter(p -> p.deliveryDate.isBefore(today))
                .forEach(p -> safely(p.id, () -> contracts.expire(p.id, today)));
    }

    private void safely(Long poolId, Runnable task) {
        try {
            task.run();
        } catch (RuntimeException e) { // one bad pool must not stop the others
            log.error("Worker failed for pool {}", poolId, e);
        }
    }
}
