package am.cropmarket.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;

@Entity @Table(name = "season_factor")
public class SeasonFactor {
    @Id public Long id;
    @Column(name = "category_id") public Long categoryId;
    public int month;
    public BigDecimal factor;
}
