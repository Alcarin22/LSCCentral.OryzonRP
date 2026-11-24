package com.taller.backend.controller;

import com.taller.backend.dto.FichajeTallerResponse;
import com.taller.backend.service.FichajeTallerService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/fichajes/taller")
public class FichajeTallerController {
    private final FichajeTallerService service;
    public FichajeTallerController(FichajeTallerService service) { this.service = service; }
    @GetMapping("/estado")
    public FichajeTallerResponse estado() { return service.obtenerEstado(); }
}
