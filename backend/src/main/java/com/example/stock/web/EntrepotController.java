package com.example.stock.web;

import com.example.stock.model.Entrepot;
import com.example.stock.service.EntrepotService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/entrepots")
public class EntrepotController {

    private final EntrepotService service;

    public EntrepotController(EntrepotService service) {
        this.service = service;
    }

    @GetMapping
    public List<Entrepot> lister() {
        return service.lister();
    }

    @GetMapping("/{id}")
    public Entrepot trouver(@PathVariable("id") Long id) {
        return service.trouver(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Entrepot creer(@Valid @RequestBody Entrepot entrepot) {
        return service.creer(entrepot);
    }

    @PutMapping("/{id}")
    public Entrepot modifier(@PathVariable("id") Long id, @Valid @RequestBody Entrepot entrepot) {
        return service.modifier(id, entrepot);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable("id") Long id) {
        service.supprimer(id);
    }
}
