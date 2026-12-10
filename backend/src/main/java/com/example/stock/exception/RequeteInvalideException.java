package com.example.stock.exception;

/** Requête incohérente sur le fond, au-delà de la validation des champs (HTTP 400). */
public class RequeteInvalideException extends RuntimeException {
    public RequeteInvalideException(String message) {
        super(message);
    }
}
