package com.example.stock.web;

import com.example.stock.exception.AccesInterditException;
import com.example.stock.exception.ConflitException;
import com.example.stock.exception.IdentifiantsInvalidesException;
import com.example.stock.exception.RequeteInvalideException;
import com.example.stock.exception.ResourceNotFoundException;
import com.example.stock.exception.StockInsuffisantException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> notFound(ResourceNotFoundException e) {
        return body(HttpStatus.NOT_FOUND, e.getMessage(), null);
    }

    @ExceptionHandler({StockInsuffisantException.class, ConflitException.class})
    public ResponseEntity<Map<String, Object>> conflit(RuntimeException e) {
        return body(HttpStatus.CONFLICT, e.getMessage(), null);
    }

    @ExceptionHandler(RequeteInvalideException.class)
    public ResponseEntity<Map<String, Object>> requeteInvalide(RequeteInvalideException e) {
        return body(HttpStatus.BAD_REQUEST, e.getMessage(), null);
    }

    @ExceptionHandler(AccesInterditException.class)
    public ResponseEntity<Map<String, Object>> accesInterdit(AccesInterditException e) {
        return body(HttpStatus.FORBIDDEN, e.getMessage(), null);
    }

    @ExceptionHandler(IdentifiantsInvalidesException.class)
    public ResponseEntity<Map<String, Object>> identifiantsInvalides(IdentifiantsInvalidesException e) {
        return body(HttpStatus.UNAUTHORIZED, e.getMessage(), null);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> integrite(DataIntegrityViolationException e) {
        return body(HttpStatus.CONFLICT,
                "Opération impossible : cet élément est lié à d'autres données (mouvements de stock, par exemple).", null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validation(MethodArgumentNotValidException e) {
        Map<String, String> erreurs = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors()
                .forEach(f -> erreurs.put(f.getField(), f.getDefaultMessage()));
        return body(HttpStatus.BAD_REQUEST, "Certains champs sont invalides.", erreurs);
    }

    private ResponseEntity<Map<String, Object>> body(HttpStatus status, String message, Object erreurs) {
        Map<String, Object> corps = new LinkedHashMap<>();
        corps.put("status", status.value());
        corps.put("message", message);
        if (erreurs != null) corps.put("erreurs", erreurs);
        return ResponseEntity.status(status).body(corps);
    }
}
