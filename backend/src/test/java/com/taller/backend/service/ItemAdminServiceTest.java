package com.taller.backend.service;

import com.taller.backend.dto.ItemAdminRequest;
import com.taller.backend.entity.Item;
import com.taller.backend.repository.ItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ItemAdminServiceTest {
    private ItemRepository repository;
    private ItemAdminService service;

    @BeforeEach
    void preparar() {
        repository = mock(ItemRepository.class);
        service = new ItemAdminService(repository);
    }

    @Test
    void crearConNombreYPrecio() {
        when(repository.findAll()).thenReturn(List.of());
        when(repository.saveAndFlush(any(Item.class))).thenAnswer(invocation -> invocation.getArgument(0));
        Item item = service.crear(new ItemAdminRequest("  Mochila  ", new BigDecimal("500")));
        assertEquals("Mochila", item.getNombre());
        assertEquals(new BigDecimal("500.00"), item.getPrecio());
        verify(repository).saveAndFlush(item);
    }

    @Test
    void actualizaLaMismaFilaYPermiteCambiarSoloElPrecio() {
        Item existente = item(3L, "Kit de reparación", "800.00");
        when(repository.findById(3L)).thenReturn(Optional.of(existente));
        when(repository.findAll()).thenReturn(List.of(existente));
        when(repository.saveAndFlush(existente)).thenReturn(existente);
        Item actualizado = service.actualizar(3L, new ItemAdminRequest("Kit de reparación", new BigDecimal("900")));
        assertSame(existente, actualizado);
        assertEquals(3L, actualizado.getId());
        assertEquals(new BigDecimal("900.00"), actualizado.getPrecio());
        verify(repository).saveAndFlush(existente);
    }

    @Test
    void impideNombresAmbiguosParaFacturacion() {
        when(repository.findAll()).thenReturn(List.of(item(1L, "Kit de reparación", "800.00")));
        var error = assertThrows(ResponseStatusException.class,
                () -> service.crear(new ItemAdminRequest("KIT DE REPARACION", new BigDecimal("900"))));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(repository, never()).saveAndFlush(any(Item.class));
    }

    private static Item item(Long id, String nombre, String precio) {
        Item item = new Item();
        ReflectionTestUtils.setField(item, "id", id);
        item.setNombre(nombre);
        item.setPrecio(new BigDecimal(precio));
        return item;
    }
}
