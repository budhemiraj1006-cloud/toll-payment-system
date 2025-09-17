package com.example.toll_plaza_system.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.example.toll_plaza_system.entity.TollPlaza;
import com.example.toll_plaza_system.exception.TollPlazaNotFoundException;
import com.example.toll_plaza_system.service.TollPlazaService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

@RestController
@RequestMapping("/api/v1/toll-plazas")
@CrossOrigin(origins = "*", maxAge = 3600)
public class TollPlazaController {

    private final TollPlazaService tollPlazaService;

    @Autowired
    public TollPlazaController(TollPlazaService tollPlazaService) {
        this.tollPlazaService = tollPlazaService;
    }

    // CRUD operations aligned with current service
    @GetMapping
    public ResponseEntity<List<TollPlaza>> getAllTollPlazas() {
        return ResponseEntity.ok(tollPlazaService.getAllTollPlazas());
    }

    @GetMapping("/{id}")
    public ResponseEntity<TollPlaza> getTollPlazaById(@PathVariable @Positive Long id) {
        return ResponseEntity.ok(tollPlazaService.getTollPlazaById(id));
    }

    @PostMapping
    public ResponseEntity<TollPlaza> createTollPlaza(@Valid @RequestBody TollPlaza request) {
        TollPlaza created = tollPlazaService.createTollPlaza(request);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<TollPlaza> updateTollPlaza(
            @PathVariable @Positive Long id,
            @Valid @RequestBody TollPlaza request) {
        TollPlaza updated = tollPlazaService.updateTollPlaza(id, request);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTollPlaza(@PathVariable @Positive Long id) {
        tollPlazaService.deleteTollPlaza(id);
        return ResponseEntity.noContent().build();
    }

    // Search endpoints
    @GetMapping("/search/location")
    public ResponseEntity<List<TollPlaza>> searchByLocation(@RequestParam String q) {
        return ResponseEntity.ok(tollPlazaService.searchByLocation(q));
    }

    @GetMapping("/search/name")
    public ResponseEntity<List<TollPlaza>> searchByName(@RequestParam String q) {
        return ResponseEntity.ok(tollPlazaService.searchByName(q));
    }
    
    // State-based endpoints
    @GetMapping("/states")
    public ResponseEntity<List<String>> getAllStates() {
        return ResponseEntity.ok(tollPlazaService.getAllStates());
    }
    
    @GetMapping("/by-state")
    public ResponseEntity<List<TollPlaza>> getTollPlazasByState(@RequestParam String state) {
        return ResponseEntity.ok(tollPlazaService.getTollPlazasByState(state));
    }

    // Count endpoint
    @GetMapping("/count")
    public ResponseEntity<Long> getTollPlazaCount() {
        return ResponseEntity.ok(tollPlazaService.getTotalCount());
    }

    // Local exception handlers (Note: Global handler is preferred)
    @ExceptionHandler(TollPlazaNotFoundException.class)
    public ResponseEntity<String> handleTollPlazaNotFound(TollPlazaNotFoundException ex) {
        return new ResponseEntity<>(ex.getMessage(), HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> handleIllegalArgument(IllegalArgumentException ex) {
        return new ResponseEntity<>(ex.getMessage(), HttpStatus.BAD_REQUEST);
    }
}