package am.cropmarket.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;

@Entity
public class Commodity {
    @Id public Long id;
    public String name;
    @Column(name = "category_id") public Long categoryId;
    @Column(name = "base_price") public BigDecimal basePrice;
    @Column(name = "shelf_life_days") public int shelfLifeDays;
}
