package com.taller.backend.controller;

import com.taller.backend.dto.ItemAdminRequest;
import com.taller.backend.entity.Item;
import com.taller.backend.service.ItemAdminService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/items")
public class ItemAdminController {
    private final ItemAdminService service;

    public ItemAdminController(ItemAdminService service) {
        this.service = service;
    }

    @GetMapping
    public List<Item> listar() {
        return service.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Item crear(@RequestBody ItemAdminRequest request) {
        return service.crear(request);
    }

    @PutMapping("/{id}")
    public Item actualizar(@PathVariable Long id, @RequestBody ItemAdminRequest request) {
        return service.actualizar(id, request);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> datosInvalidos(IllegalArgumentException e) {
        String mensaje = e.getMessage() == null ? "Los datos del ítem no son válidos." : e.getMessage();
        return ResponseEntity.badRequest().body(Map.of("message", mensaje));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> errorCatalogo(ResponseStatusException e) {
        String mensaje = e.getReason() == null ? "No se pudo modificar el ítem." : e.getReason();
        return ResponseEntity.status(e.getStatusCode()).body(Map.of("message", mensaje));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> conflictoCatalogo() {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("message", "El nombre ya existe o el ítem no se puede guardar. Revisa los datos."));
    }
}
