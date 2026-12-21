package am.cropmarket.audit;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Each price entry stores the hash of the previous one, so edits, deletions and reordering are detectable. */
public final class HashChain {
    public static final String GENESIS = "0".repeat(64);

    public record Entry(long poolId, BigDecimal pooledKg, BigDecimal unitPrice, String explanation,
                        Instant createdAt, String prevHash, String hash) {}

    private HashChain() {}

    public static String hash(String prevHash, long poolId, BigDecimal pooledKg, BigDecimal unitPrice,
                              String explanation, Instant createdAt) {
        return Hashing.sha256(String.join("|", prevHash, Long.toString(poolId), Hashing.num(pooledKg),
                Hashing.num(unitPrice), explanation, Long.toString(createdAt.toEpochMilli())));
    }

    /** @return index of the first broken entry, or -1 when the whole chain is intact */
    public static int firstBroken(List<Entry> entries) {
        String expectedPrev = GENESIS;
        for (int i = 0; i < entries.size(); i++) {
            Entry e = entries.get(i);
            String recomputed = hash(e.prevHash(), e.poolId(), e.pooledKg(), e.unitPrice(), e.explanation(), e.createdAt());
            if (!e.prevHash().equals(expectedPrev) || !e.hash().equals(recomputed)) return i;
            expectedPrev = e.hash();
        }
        return -1;
    }
}
