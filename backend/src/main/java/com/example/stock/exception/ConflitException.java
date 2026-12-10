package com.example.stock.exception;

/** Opération refusée car elle entre en conflit avec l'état actuel des données (HTTP 409). */
public class ConflitException extends RuntimeException {
    public ConflitException(String message) {
        super(message);
    }
}
