package com.taller.backend.service;

import com.taller.backend.dto.ItemAdminRequest;
import com.taller.backend.entity.Item;
import com.taller.backend.repository.ItemRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

@Service
public class ItemAdminService {
    private final ItemRepository items;

    public ItemAdminService(ItemRepository items) {
        this.items = items;
    }

    @Transactional(readOnly = true)
    public List<Item> listar() {
        return items.findAll(Sort.by(Sort.Direction.ASC, "nombre"));
    }

    @Transactional
    public Item crear(ItemAdminRequest request) {
        return guardar(new Item(), request);
    }

    @Transactional
    public Item actualizar(Long id, ItemAdminRequest request) {
        Item item = items.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El ítem ya no existe."));
        return guardar(item, request);
    }

    private Item guardar(Item item, ItemAdminRequest request) {
        if (request == null) throw new IllegalArgumentException("Introduce el nombre y el precio.");
        String nombre = ItemCatalogoValidacion.nombre(request.nombre());
        BigDecimal precio = ItemCatalogoValidacion.precio(request.precio(), item.getPrecio());
        String clave = ItemCatalogoValidacion.normalizar(nombre);

        boolean duplicado = items.findAll().stream()
                .filter(otro -> !Objects.equals(otro.getId(), item.getId()))
                .anyMatch(otro -> ItemCatalogoValidacion.normalizar(otro.getNombre()).equals(clave));
        if (duplicado) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un ítem con ese nombre.");
        }

        // La edición nunca escribe en factura_items ni en facturas.
        item.setNombre(nombre);
        item.setPrecio(precio);
        return items.saveAndFlush(item);
    }
}
