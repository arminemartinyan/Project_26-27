package am.cropmarket.service;

import static org.springframework.http.HttpStatus.*;

import am.cropmarket.audit.HashChain;
import am.cropmarket.domain.*;
import am.cropmarket.pricing.*;
import am.cropmarket.repo.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PoolService {
    private final PoolRepository pools;
    private final ContributionRepository contributions;
    private final PriceHistoryRepository history;
    private final CommodityRepository commodities;
    private final SupplierRepository suppliers;
    private final BuyerRepository buyers;
    private final RuleResolver resolver;
    private final BigDecimal floorRatio;

    public PoolService(PoolRepository pools, ContributionRepository contributions, PriceHistoryRepository history,
                       CommodityRepository commodities, SupplierRepository suppliers, BuyerRepository buyers,
                       RuleResolver resolver, @Value("${market.price-floor-ratio}") BigDecimal floorRatio) {
        this.pools = pools;
        this.contributions = contributions;
        this.history = history;
        this.commodities = commodities;
        this.suppliers = suppliers;
        this.buyers = buyers;
        this.resolver = resolver;
        this.floorRatio = floorRatio;
    }

    @Transactional
    public Pool open(Long buyerId, Long commodityId, BigDecimal targetKg, LocalDate harvest, LocalDate delivery) {
        if (delivery.isBefore(harvest)) {
            throw new MarketException(BAD_REQUEST, "Delivery date cannot be before harvest date");
        }
        buyers.findById(buyerId).orElseThrow(() -> new MarketException(NOT_FOUND, "Buyer " + buyerId + " not found"));
        Pool pool = new Pool();
        pool.buyerId = buyerId;
        pool.commodityId = commodityId;
        pool.targetKg = targetKg;
        pool.harvestDate = harvest;
        pool.deliveryDate = delivery;
        PriceQuote quote = quote(pool);
        pool.unitPrice = quote.unitPrice();
        pools.save(pool);
        record(pool, quote);
        return pool;
    }

    /** Adds a supplier and recalculates the price atomically. The row lock serialises concurrent joins. */
    @Transactional
    public Pool join(Long poolId, Long supplierId, BigDecimal quantityKg) {
        Pool pool = pools.lockById(poolId)
                .orElseThrow(() -> new MarketException(NOT_FOUND, "Pool " + poolId + " not found"));
        if (pool.status != PoolStatus.OPEN) {
            throw new MarketException(CONFLICT, "Pool is not open (status " + pool.status + ")");
        }
        suppliers.findById(supplierId)
                .orElseThrow(() -> new MarketException(NOT_FOUND, "Supplier " + supplierId + " not found"));
        if (contributions.existsByPoolIdAndSupplierId(poolId, supplierId)) {
            throw new MarketException(CONFLICT, "Supplier has already joined this pool");
        }
        Contribution c = new Contribution();
        c.poolId = poolId;
        c.supplierId = supplierId;
        c.quantityKg = quantityKg;
        contributions.save(c);

        pool.pooledKg = pool.pooledKg.add(quantityKg);
        PriceQuote quote = quote(pool);
        pool.unitPrice = quote.unitPrice();
        if (pool.pooledKg.compareTo(pool.targetKg) >= 0) {
            StateMachine.move(pool, PoolStatus.TARGET_REACHED); // picked up by the execution worker
        }
        record(pool, quote);
        return pool;
    }

    private PriceQuote quote(Pool pool) {
        Commodity commodity = commodities.findById(pool.commodityId)
                .orElseThrow(() -> new MarketException(NOT_FOUND, "Commodity " + pool.commodityId + " not found"));
        return PricingEngine.quote(commodity.basePrice, commodity.shelfLifeDays, pool.harvestDate,
                pool.deliveryDate, pool.pooledKg, resolver.resolve(commodity.categoryId), floorRatio);
    }

    private void record(Pool pool, PriceQuote quote) {
        PriceHistory h = new PriceHistory();
        h.poolId = pool.id;
        h.pooledKg = pool.pooledKg;
        h.unitPrice = quote.unitPrice();
        h.explanation = quote.explanation();
        h.prevHash = history.findFirstByPoolIdOrderByIdDesc(pool.id).map(x -> x.entryHash).orElse(HashChain.GENESIS);
        h.entryHash = HashChain.hash(h.prevHash, pool.id, h.pooledKg, h.unitPrice, h.explanation, h.createdAt);
        history.save(h);
    }
}
