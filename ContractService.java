package am.cropmarket.service;

import am.cropmarket.audit.ContractDigest;
import am.cropmarket.domain.*;
import am.cropmarket.repo.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ContractService {
    private final PoolRepository pools;
    private final BuyerRepository buyers;
    private final SupplierRepository suppliers;
    private final ContributionRepository contributions;
    private final EscrowRepository escrows;
    private final ClearingCommandRepository commands;
    private final NotificationRepository notifications;
    private final BigDecimal escrowRate;

    public ContractService(PoolRepository pools, BuyerRepository buyers, SupplierRepository suppliers,
                           ContributionRepository contributions, EscrowRepository escrows,
                           ClearingCommandRepository commands, NotificationRepository notifications,
                           @Value("${market.escrow-rate}") BigDecimal escrowRate) {
        this.pools = pools;
        this.buyers = buyers;
        this.suppliers = suppliers;
        this.contributions = contributions;
        this.escrows = escrows;
        this.commands = commands;
        this.notifications = notifications;
        this.escrowRate = escrowRate;
    }

    /** All or nothing: escrow, clearing commands, notifications and status change share one transaction. */
    @Transactional
    public void execute(Long poolId) {
        Pool pool = pools.lockById(poolId).orElseThrow();
        if (pool.status != PoolStatus.TARGET_REACHED) return; // already handled: safe to call twice

        Buyer buyer = buyers.lockById(pool.buyerId).orElseThrow();
        BigDecimal total = money(pool.pooledKg.multiply(pool.unitPrice));
        BigDecimal deposit = money(total.multiply(escrowRate));

        if (buyer.balance.compareTo(deposit) < 0) {
            StateMachine.move(pool, PoolStatus.ESCROW_FAILED);
            notify(pool, buyer.name, "Escrow of " + deposit + " AMD failed: insufficient balance");
            return;
        }
        buyer.balance = buyer.balance.subtract(deposit);
        Escrow escrow = new Escrow();
        escrow.poolId = pool.id;
        escrow.buyerId = buyer.id;
        escrow.amount = deposit;
        escrows.save(escrow);

        List<Contribution> parts = contributions.findByPoolIdOrderById(pool.id);
        for (Contribution part : parts) {
            ClearingCommand cmd = new ClearingCommand();
            cmd.contributionId = part.id;
            cmd.quantityKg = part.quantityKg;
            cmd.payout = money(part.quantityKg.multiply(pool.unitPrice));
            commands.save(cmd);
            Supplier s = suppliers.findById(part.supplierId).orElseThrow();
            notify(pool, s.name, "Dispatch %s kg by %s at %s AMD/kg"
                    .formatted(part.quantityKg, pool.deliveryDate, pool.unitPrice));
        }
        pool.contractDigest = ContractDigest.of(pool.id, pool.buyerId, pool.commodityId, pool.unitPrice,
                pool.pooledKg, pool.deliveryDate,
                parts.stream().map(c -> new ContractDigest.Part(c.supplierId, c.quantityKg)).toList());
        pool.contractNumber = ContractDigest.number(java.time.LocalDate.now(java.time.ZoneId.of("Asia/Yerevan")),
                pool.contractDigest);
        notify(pool, buyer.name, "Contract %s confirmed: %s kg, total %s AMD, deposit locked %s AMD"
                .formatted(pool.contractNumber, pool.pooledKg, total, deposit));
        StateMachine.move(pool, PoolStatus.CONTRACTED);
    }

    @Transactional
    public Buyer topUp(Long buyerId, BigDecimal amount) {
        Buyer buyer = buyers.lockById(buyerId).orElseThrow(() ->
                new MarketException(org.springframework.http.HttpStatus.NOT_FOUND, "Buyer not found"));
        buyer.balance = buyer.balance.add(amount);
        // give this buyer's failed pools another attempt
        pools.findByStatus(PoolStatus.ESCROW_FAILED).stream()
                .filter(p -> p.buyerId.equals(buyerId))
                .forEach(p -> StateMachine.move(p, PoolStatus.TARGET_REACHED));
        return buyer;
    }

    /** An unfilled pool whose delivery date has passed is closed. */
    @Transactional
    public void expire(Long poolId, java.time.LocalDate today) {
        Pool pool = pools.lockById(poolId).orElseThrow();
        if (pool.status == PoolStatus.OPEN && pool.deliveryDate.isBefore(today)) {
            StateMachine.move(pool, PoolStatus.EXPIRED);
        }
    }

    /** Buyer confirms receipt: the rest of the price is charged and the deposit is released to the suppliers. */
    @Transactional
    public Pool confirmDelivery(Long poolId) {
        Pool pool = pools.lockById(poolId).orElseThrow(() -> new MarketException(
                org.springframework.http.HttpStatus.NOT_FOUND, "Pool " + poolId + " not found"));
        Buyer buyer = buyers.lockById(pool.buyerId).orElseThrow();
        Escrow escrow = escrows.findByPoolId(poolId).orElseThrow(() -> new MarketException(
                org.springframework.http.HttpStatus.CONFLICT, "Pool has no contract yet"));
        BigDecimal remainder = money(pool.pooledKg.multiply(pool.unitPrice)).subtract(escrow.amount);
        if (buyer.balance.compareTo(remainder) < 0) {
            throw new MarketException(org.springframework.http.HttpStatus.CONFLICT,
                    "Buyer balance is too low for the remaining " + remainder + " AMD");
        }
        StateMachine.move(pool, PoolStatus.DELIVERED); // rejects every status except CONTRACTED
        buyer.balance = buyer.balance.subtract(remainder);
        escrow.status = "RELEASED";
        for (Contribution part : contributions.findByPoolIdOrderById(poolId)) {
            Supplier s = suppliers.findById(part.supplierId).orElseThrow();
            notify(pool, s.name, "Payout released: " + money(part.quantityKg.multiply(pool.unitPrice)) + " AMD");
        }
        return pool;
    }

    /** Cancels a pool. A locked deposit goes back to the buyer. */
    @Transactional
    public Pool cancel(Long poolId) {
        Pool pool = pools.lockById(poolId).orElseThrow(() -> new MarketException(
                org.springframework.http.HttpStatus.NOT_FOUND, "Pool " + poolId + " not found"));
        StateMachine.move(pool, PoolStatus.CANCELLED);
        Buyer buyer = buyers.lockById(pool.buyerId).orElseThrow();
        escrows.findByPoolId(poolId).filter(e -> e.status.equals("LOCKED")).ifPresent(e -> {
            buyer.balance = buyer.balance.add(e.amount);
            e.status = "REFUNDED";
            notify(pool, buyer.name, "Pool cancelled: deposit of " + e.amount + " AMD refunded");
        });
        return pool;
    }

    private void notify(Pool pool, String recipient, String message) {
        Notification n = new Notification();
        n.poolId = pool.id;
        n.recipient = recipient;
        n.message = message;
        notifications.save(n);
    }

    private static BigDecimal money(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP);
    }
}
