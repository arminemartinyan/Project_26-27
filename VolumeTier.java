package am.cropmarket.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;

@Entity @Table(name = "volume_tier")
public class VolumeTier {
    @Id public Long id;
    @Column(name = "category_id") public Long categoryId;
    @Column(name = "min_kg") public BigDecimal minKg;
    @Column(name = "discount_pct") public BigDecimal discountPct;
}
