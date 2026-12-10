package com.example.stock.exception;

/** Pseudo ou mot de passe incorrect (HTTP 401). Le message ne dit pas lequel des deux est faux. */
public class IdentifiantsInvalidesException extends RuntimeException {
    public IdentifiantsInvalidesException() {
        super("Pseudo ou mot de passe incorrect.");
    }
}
