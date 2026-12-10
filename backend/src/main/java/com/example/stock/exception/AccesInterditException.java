package com.example.stock.exception;

/** L'utilisateur est connecté mais n'a pas le droit d'effectuer cette action (HTTP 403). */
public class AccesInterditException extends RuntimeException {
    public AccesInterditException(String message) {
        super(message);
    }
}
