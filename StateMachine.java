package am.cropmarket.service;

import am.cropmarket.domain.*;
import org.springframework.http.HttpStatus;

final class StateMachine {
    private StateMachine() {}

    static void move(Pool pool, PoolStatus to) {
        if (!PoolTransitions.allowed(pool.status, to)) {
            throw new MarketException(HttpStatus.CONFLICT, "Pool cannot change from " + pool.status + " to " + to);
        }
        pool.status = to;
    }
}
