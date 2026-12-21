package am.cropmarket.pricing;

import am.cropmarket.domain.Category;
import am.cropmarket.repo.*;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.stereotype.Component;

/**
 * Deduces which rules apply to a category by walking up the taxonomy.
 * Volume and freshness curves: the nearest category that defines one wins.
 * Season factors: resolved month by month, nearest category wins.
 */
@Component
public class RuleResolver {
    private final CategoryRepository categories;
    private final VolumeTierRepository tiers;
    private final SeasonFactorRepository seasons;
    private final FreshnessPointRepository freshness;

    public RuleResolver(CategoryRepository categories, VolumeTierRepository tiers,
                        SeasonFactorRepository seasons, FreshnessPointRepository freshness) {
        this.categories = categories;
        this.tiers = tiers;
        this.seasons = seasons;
        this.freshness = freshness;
    }

    public PriceRules resolve(Long categoryId) {
        NavigableMap<BigDecimal, BigDecimal> volume = new TreeMap<>();
        NavigableMap<BigDecimal, BigDecimal> fresh = new TreeMap<>();
        Map<Integer, BigDecimal> season = new HashMap<>();
        Long id = categoryId;
        while (id != null) {
            Category c = categories.findById(id).orElseThrow();
            if (volume.isEmpty()) tiers.findByCategoryId(id).forEach(t -> volume.put(t.minKg, t.discountPct));
            if (fresh.isEmpty()) freshness.findByCategoryId(id).forEach(p -> fresh.put(p.remainingFraction, p.factor));
            seasons.findByCategoryId(id).forEach(s -> season.putIfAbsent(s.month, s.factor));
            id = c.parentId;
        }
        return new PriceRules(volume, season, fresh);
    }
}
