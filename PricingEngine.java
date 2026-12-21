package am.cropmarket.pricing;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.NavigableMap;

/**
 * fair price = base x (1 - volume discount) x season factor x freshness factor,
 * never below base x floorRatio. Pure function: no database, no clock.
 */
public final class PricingEngine {

    public static PriceQuote quote(BigDecimal basePrice, int shelfLifeDays, LocalDate harvest,
                                   LocalDate delivery, BigDecimal pooledKg, PriceRules rules,
                                   BigDecimal floorRatio) {
        Map.Entry<BigDecimal, BigDecimal> tier = rules.volumeTiers().floorEntry(pooledKg);
        BigDecimal discount = tier == null ? BigDecimal.ZERO : tier.getValue();
        BigDecimal season = rules.seasonFactors().getOrDefault(delivery.getMonthValue(), BigDecimal.ONE);

        long age = ChronoUnit.DAYS.between(harvest, delivery);
        double left = Math.max(0, (shelfLifeDays - age) / (double) shelfLifeDays);
        BigDecimal remaining = BigDecimal.valueOf(Math.min(1, left)).setScale(3, RoundingMode.HALF_UP);
        BigDecimal fresh = interpolate(rules.freshness(), remaining);

        BigDecimal price = basePrice
                .multiply(BigDecimal.ONE.subtract(discount.movePointLeft(2)))
                .multiply(season)
                .multiply(fresh);
        BigDecimal floor = basePrice.multiply(floorRatio);
        boolean floored = price.compareTo(floor) < 0;
        BigDecimal result = (floored ? floor : price).setScale(2, RoundingMode.HALF_UP);

        String why = "base %s AMD/kg; volume discount %s%% at %s kg; season x%s (month %d); freshness x%s (%s shelf life left)%s"
                .formatted(plain(basePrice), plain(discount), plain(pooledKg), plain(season),
                        delivery.getMonthValue(), plain(fresh), plain(remaining),
                        floored ? "; price floor applied" : "");
        return new PriceQuote(result, discount, season, fresh, floored, why);
    }

    /** Piecewise-linear interpolation; flat outside the curve. */
    static BigDecimal interpolate(NavigableMap<BigDecimal, BigDecimal> curve, BigDecimal x) {
        if (curve.isEmpty()) return BigDecimal.ONE;
        var lo = curve.floorEntry(x);
        var hi = curve.ceilingEntry(x);
        if (lo == null) return hi.getValue();
        if (hi == null || lo.getKey().compareTo(hi.getKey()) == 0) return lo.getValue();
        BigDecimal ratio = x.subtract(lo.getKey())
                .divide(hi.getKey().subtract(lo.getKey()), MathContext.DECIMAL64);
        return lo.getValue().add(hi.getValue().subtract(lo.getValue()).multiply(ratio))
                .setScale(3, RoundingMode.HALF_UP);
    }

    private static String plain(BigDecimal v) {
        return v.stripTrailingZeros().toPlainString();
    }
}
