package am.cropmarket.pricing;

import java.math.BigDecimal;
import java.util.NavigableMap;
import java.util.Map;

/** Rule curves already resolved for one commodity. */
public record PriceRules(
        NavigableMap<BigDecimal, BigDecimal> volumeTiers,   // min kg -> discount %
        Map<Integer, BigDecimal> seasonFactors,             // month -> multiplier
        NavigableMap<BigDecimal, BigDecimal> freshness) {   // remaining shelf life -> multiplier
}
