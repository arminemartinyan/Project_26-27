package am.cropmarket.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;

@Entity
public class Category {
    @Id public Long id;
    public String name;
    @Column(name = "parent_id") public Long parentId;
}
