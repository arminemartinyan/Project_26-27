package am.cropmarket.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;

@Entity
public class Notification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(name = "pool_id") public Long poolId;
    public String recipient;
    public String message;
    @Column(name = "created_at") public Instant createdAt = Instant.now();
}
