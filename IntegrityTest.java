package am.cropmarket;

import static am.cropmarket.domain.PoolStatus.*;
import static org.junit.jupiter.api.Assertions.*;

import am.cropmarket.audit.*;
import am.cropmarket.domain.PoolTransitions;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class IntegrityTest {
    static BigDecimal d(String s) { return new BigDecimal(s); }
    final Instant t = Instant.parse("2027-06-01T10:00:00.123Z");

    List<HashChain.Entry> chain(int n) {
        List<HashChain.Entry> list = new ArrayList<>();
        String prev = HashChain.GENESIS;
        for (int i = 0; i < n; i++) {
            BigDecimal kg = d("100").multiply(BigDecimal.valueOf(i));
            String h = HashChain.hash(prev, 1, kg, d("400"), "why " + i, t);
            list.add(new HashChain.Entry(1, kg, d("400"), "why " + i, t, prev, h));
            prev = h;
        }
        return list;
    }

    @Test void intactChainPasses() { assertEquals(-1, HashChain.firstBroken(chain(4))); }

    @Test void editedPriceIsDetectedAtItsPosition() {
        List<HashChain.Entry> c = chain(4);
        HashChain.Entry e = c.get(2);
        c.set(2, new HashChain.Entry(1, e.pooledKg(), d("100"), e.explanation(), e.createdAt(), e.prevHash(), e.hash()));
        assertEquals(2, HashChain.firstBroken(c));
    }

    @Test void deletedEntryBreaksTheChain() {
        List<HashChain.Entry> c = chain(4);
        c.remove(1);
        assertEquals(1, HashChain.firstBroken(c));
    }

    @Test void numberScaleDoesNotChangeTheHash() {
        assertEquals(HashChain.hash("p", 1, d("600"), d("380"), "x", t), HashChain.hash("p", 1, d("600.00"), d("380.0"), "x", t));
    }

    @Test void contractDigestChangesWithAnyTerm() {
        var parts = List.of(new ContractDigest.Part(1, d("600")), new ContractDigest.Part(2, d("400")));
        String base = ContractDigest.of(1, 1, 1, d("360"), d("1000"), LocalDate.of(2027, 6, 2), parts);
        assertEquals(64, base.length());
        assertNotEquals(base, ContractDigest.of(1, 1, 1, d("361"), d("1000"), LocalDate.of(2027, 6, 2), parts));
        assertNotEquals(base, ContractDigest.of(1, 1, 1, d("360"), d("1000"), LocalDate.of(2027, 6, 2),
                List.of(new ContractDigest.Part(1, d("500")), new ContractDigest.Part(2, d("500")))));
        assertTrue(ContractDigest.number(LocalDate.of(2027, 6, 2), base).startsWith("CP-20270602-"));
    }

    @Test void lifeCycleTableAllowsOnlyDocumentedMoves() {
        assertTrue(PoolTransitions.allowed(OPEN, TARGET_REACHED));
        assertTrue(PoolTransitions.allowed(ESCROW_FAILED, TARGET_REACHED));
        assertTrue(PoolTransitions.allowed(CONTRACTED, DELIVERED));
        assertFalse(PoolTransitions.allowed(OPEN, CONTRACTED));
        assertFalse(PoolTransitions.allowed(DELIVERED, CANCELLED));
        assertFalse(PoolTransitions.allowed(EXPIRED, OPEN));
    }
}
