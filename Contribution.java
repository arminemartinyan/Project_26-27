package am.cropmarket.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;

@Entity
public class Contribution {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(name = "pool_id") public Long poolId;
    @Column(name = "supplier_id") public Long supplierId;
    @Column(name = "quantity_kg") public BigDecimal quantityKg;
}
