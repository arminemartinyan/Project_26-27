package am.cropmarket.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;

@Entity @Table(name = "price_history")
public class PriceHistory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(name = "pool_id") public Long poolId;
    @Column(name = "pooled_kg") public BigDecimal pooledKg;
    @Column(name = "unit_price") public BigDecimal unitPrice;
    public String explanation;
    @Column(name = "prev_hash") public String prevHash = "";
    @Column(name = "entry_hash") public String entryHash = "";
    @Column(name = "created_at") public Instant createdAt = Instant.now().truncatedTo(java.time.temporal.ChronoUnit.MILLIS);
}
