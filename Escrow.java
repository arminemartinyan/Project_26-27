package am.cropmarket.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;

@Entity
public class Escrow {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(name = "pool_id") public Long poolId;
    @Column(name = "buyer_id") public Long buyerId;
    public BigDecimal amount;
    public String status = "LOCKED";
    @Column(name = "locked_at") public Instant lockedAt = Instant.now();
}
