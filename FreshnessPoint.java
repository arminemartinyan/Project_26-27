package am.cropmarket.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;

@Entity @Table(name = "freshness_point")
public class FreshnessPoint {
    @Id public Long id;
    @Column(name = "category_id") public Long categoryId;
    @Column(name = "remaining_fraction") public BigDecimal remainingFraction;
    public BigDecimal factor;
}
