package am.cropmarket.service;

import org.springframework.http.HttpStatus;

public class MarketException extends RuntimeException {
    public final HttpStatus status;

    public MarketException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }
}
