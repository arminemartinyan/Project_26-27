package am.cropmarket.pricing;

import java.math.BigDecimal;

public record PriceQuote(BigDecimal unitPrice, BigDecimal discountPct, BigDecimal seasonFactor,
                         BigDecimal freshnessFactor, boolean floorApplied, String explanation) {
}
