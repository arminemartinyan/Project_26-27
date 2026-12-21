import am.cropmarket.audit.*;
import am.cropmarket.domain.*;
import am.cropmarket.pricing.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

/** Runs the real pricing, hash-chain, fingerprint and life-cycle classes. Needs only a JDK: see scripts/demo-pure.sh */
public class IntegrityDemo {
    static BigDecimal d(String s) { return new BigDecimal(s); }

    public static void main(String[] args) {
        // Rules copied from the tomato seed data (V2__seed.sql)
        PriceRules rules = new PriceRules(
                new TreeMap<>(Map.of(d("0"), d("0"), d("500"), d("5"), d("1000"), d("10"), d("2000"), d("15"))),
                Map.of(12, d("1.10")),
                new TreeMap<>(Map.of(d("0"), d("0.5"), d("0.5"), d("0.85"), d("0.8"), d("1"), d("1"), d("1"))));
        LocalDate harvest = LocalDate.of(2027, 6, 1), delivery = harvest.plusDays(1);

        System.out.println("== 1. Pricing: tomato pool, target 1000 kg, delivery one day after harvest");
        String[] kg = {"0", "600", "1000"};
        List<HashChain.Entry> chain = new ArrayList<>();
        String prev = HashChain.GENESIS;
        for (String k : kg) {
            PriceQuote q = PricingEngine.quote(d("400"), 10, harvest, delivery, d(k), rules, d("0.60"));
            System.out.printf("pooled %5s kg -> %s AMD/kg%n   reason: %s%n", k, q.unitPrice(), q.explanation());
            Instant at = Instant.parse("2027-05-01T10:00:00.000Z").plusSeconds(chain.size() * 60L);
            String h = HashChain.hash(prev, 1, d(k), q.unitPrice(), q.explanation(), at);
            chain.add(new HashChain.Entry(1, d(k), q.unitPrice(), q.explanation(), at, prev, h));
            prev = h;
        }

        System.out.println("\n== 2. Hash chain of the price history");
        for (int i = 0; i < chain.size(); i++)
            System.out.printf("entry %d  prev=%s...  hash=%s...%n", i + 1, chain.get(i).prevHash().substring(0, 10), chain.get(i).hash().substring(0, 10));
        System.out.println("verification of intact chain: first broken entry = " + HashChain.firstBroken(chain) + "  (-1 means intact)");
        HashChain.Entry e = chain.get(1);
        chain.set(1, new HashChain.Entry(1, e.pooledKg(), d("1"), e.explanation(), e.createdAt(), e.prevHash(), e.hash()));
        System.out.println("after changing entry 2 price from 380 to 1: first broken entry = " + (HashChain.firstBroken(chain) + 1) + "  (tampering detected)");

        System.out.println("\n== 3. Contract fingerprint");
        var parts = List.of(new ContractDigest.Part(1, d("600")), new ContractDigest.Part(2, d("400")));
        String digest = ContractDigest.of(1, 1, 1, d("360"), d("1000"), delivery, parts);
        System.out.println("digest : " + digest);
        System.out.println("number : " + ContractDigest.number(LocalDate.of(2027, 6, 2), digest));
        String altered = ContractDigest.of(1, 1, 1, d("361"), d("1000"), delivery, parts);
        System.out.println("price changed to 361 -> digest matches original? " + digest.equals(altered));

        System.out.println("\n== 4. Pool life cycle (allowed transitions)");
        for (PoolStatus from : PoolStatus.values()) {
            List<String> to = new ArrayList<>();
            for (PoolStatus t : PoolStatus.values()) if (PoolTransitions.allowed(from, t)) to.add(t.name());
            System.out.printf("%-14s -> %s%n", from, to.isEmpty() ? "(final)" : String.join(", ", to));
        }
    }
}
