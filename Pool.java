package am.cropmarket.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;

@Entity
public class Pool {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(name = "buyer_id") public Long buyerId;
    @Column(name = "commodity_id") public Long commodityId;
    @Column(name = "target_kg") public BigDecimal targetKg;
    @Column(name = "pooled_kg") public BigDecimal pooledKg = BigDecimal.ZERO;
    @Column(name = "unit_price") public BigDecimal unitPrice;
    @Column(name = "harvest_date") public LocalDate harvestDate;
    @Column(name = "delivery_date") public LocalDate deliveryDate;
    @Enumerated(EnumType.STRING) public PoolStatus status = PoolStatus.OPEN;
    @Column(name = "contract_number") public String contractNumber;
    @Column(name = "contract_digest") public String contractDigest;
    @Version public long version;
}
