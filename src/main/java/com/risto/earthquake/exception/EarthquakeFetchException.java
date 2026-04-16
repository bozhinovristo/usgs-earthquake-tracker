package com.risto.earthquake.exception;

public class EarthquakeFetchException extends RuntimeException {
    public EarthquakeFetchException(String message, Throwable cause) {
        super(message, cause);
    }

    public EarthquakeFetchException(String message) {
        super(message);
    }
}
