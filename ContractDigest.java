package am.cropmarket.audit;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Fingerprint of the agreed terms. Any later change to price, volume, parties or shares changes it. */
public final class ContractDigest {
    public record Part(long supplierId, BigDecimal quantityKg) {}

    private ContractDigest() {}

    public static String of(long poolId, long buyerId, long commodityId, BigDecimal unitPrice,
                            BigDecimal pooledKg, LocalDate delivery, List<Part> parts) {
        StringBuilder s = new StringBuilder("pool=%d;buyer=%d;commodity=%d;price=%s;kg=%s;delivery=%s;"
                .formatted(poolId, buyerId, commodityId, Hashing.num(unitPrice), Hashing.num(pooledKg), delivery));
        parts.forEach(p -> s.append(p.supplierId()).append(':').append(Hashing.num(p.quantityKg())).append(';'));
        return Hashing.sha256(s.toString());
    }

    public static String number(LocalDate day, String digest) {
        return "CP-" + day.toString().replace("-", "") + "-" + digest.substring(0, 8).toUpperCase();
    }
}
