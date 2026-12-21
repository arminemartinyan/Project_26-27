package am.cropmarket.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;

@Entity @Table(name = "clearing_command")
public class ClearingCommand {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(name = "contribution_id") public Long contributionId;
    @Column(name = "quantity_kg") public BigDecimal quantityKg;
    public BigDecimal payout;
    @Column(name = "created_at") public Instant createdAt = Instant.now();
}
