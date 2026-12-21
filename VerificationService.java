package am.cropmarket.service;

import am.cropmarket.audit.*;
import am.cropmarket.domain.*;
import am.cropmarket.repo.*;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Independent re-check: recomputes the price chain and the contract fingerprint from stored data. */
@Service
public class VerificationService {
    public record Result(int priceEntries, boolean priceHistoryIntact, Integer firstBrokenEntry,
                         String contractNumber, Boolean contractIntact) {}

    private final PoolRepository pools;
    private final PriceHistoryRepository history;
    private final ContributionRepository contributions;

    public VerificationService(PoolRepository pools, PriceHistoryRepository history,
                               ContributionRepository contributions) {
        this.pools = pools;
        this.history = history;
        this.contributions = contributions;
    }

    @Transactional(readOnly = true)
    public Result verify(Long poolId) {
        Pool pool = pools.findById(poolId)
                .orElseThrow(() -> new MarketException(HttpStatus.NOT_FOUND, "Pool " + poolId + " not found"));
        List<HashChain.Entry> chain = history.findByPoolIdOrderById(poolId).stream()
                .map(h -> new HashChain.Entry(h.poolId, h.pooledKg, h.unitPrice, h.explanation, h.createdAt,
                        h.prevHash, h.entryHash)).toList();
        int broken = HashChain.firstBroken(chain);
        Boolean contractOk = null;
        if (pool.contractDigest != null) {
            String again = ContractDigest.of(pool.id, pool.buyerId, pool.commodityId, pool.unitPrice, pool.pooledKg,
                    pool.deliveryDate, contributions.findByPoolIdOrderById(poolId).stream()
                            .map(c -> new ContractDigest.Part(c.supplierId, c.quantityKg)).toList());
            contractOk = again.equals(pool.contractDigest);
        }
        return new Result(chain.size(), broken < 0, broken < 0 ? null : broken, pool.contractNumber, contractOk);
    }
}
