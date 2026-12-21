package am.cropmarket;

import static org.junit.jupiter.api.Assertions.*;

import am.cropmarket.pricing.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.Test;

class PricingEngineTest {
    static BigDecimal d(String s) { return new BigDecimal(s); }

    final PriceRules rules = new PriceRules(
            new TreeMap<>(Map.of(d("0"), d("0"), d("500"), d("5"), d("1000"), d("10"))),
            Map.of(1, d("1.2")),
            new TreeMap<>(Map.of(d("0"), d("0.5"), d("0.5"), d("0.85"), d("0.8"), d("1"))));

    PriceQuote quote(String kg, LocalDate harvest, LocalDate delivery) {
        return PricingEngine.quote(d("400"), 10, harvest, delivery, d(kg), rules, d("0.60"));
    }

    final LocalDate june = LocalDate.of(2027, 6, 1);

    @Test void noDiscountBelowFirstTier() {
        assertEquals(d("400.00"), quote("499.99", june, june).unitPrice());
    }

    @Test void tierBoundaryIsInclusive() {
        assertEquals(d("380.00"), quote("500", june, june).unitPrice());
        assertEquals(d("360.00"), quote("1000", june, june).unitPrice());
    }

    @Test void seasonUsesDeliveryMonth() {
        LocalDate jan = LocalDate.of(2027, 1, 10);
        assertEquals(d("480.00"), quote("0", jan, jan).unitPrice());
    }

    @Test void freshnessIsInterpolated() {
        // 4 of 10 days used -> 0.6 left -> one third of the way from 0.85 to 1.00 = 0.90
        assertEquals(d("360.00"), quote("0", june, june.plusDays(4)).unitPrice());
    }

    @Test void priceNeverFallsBelowFloor() {
        PriceQuote q = quote("1000", june, june.plusDays(30));
        assertTrue(q.floorApplied());
        assertEquals(d("240.00"), q.unitPrice());
    }
}
