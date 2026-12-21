package am.cropmarket.domain;

import static am.cropmarket.domain.PoolStatus.*;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

/** The whole pool life cycle as one table: what may follow what. */
public final class PoolTransitions {
    private static final Map<PoolStatus, Set<PoolStatus>> ALLOWED = new EnumMap<>(PoolStatus.class);
    static {
        ALLOWED.put(OPEN, Set.of(TARGET_REACHED, EXPIRED, CANCELLED));
        ALLOWED.put(TARGET_REACHED, Set.of(CONTRACTED, ESCROW_FAILED));
        ALLOWED.put(ESCROW_FAILED, Set.of(TARGET_REACHED, CANCELLED));
        ALLOWED.put(CONTRACTED, Set.of(DELIVERED, CANCELLED));
        ALLOWED.put(DELIVERED, Set.of());
        ALLOWED.put(EXPIRED, Set.of());
        ALLOWED.put(CANCELLED, Set.of());
    }

    private PoolTransitions() {}

    public static boolean allowed(PoolStatus from, PoolStatus to) {
        return ALLOWED.get(from).contains(to);
    }
}
