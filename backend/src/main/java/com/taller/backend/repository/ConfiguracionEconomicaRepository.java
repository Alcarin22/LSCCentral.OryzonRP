package com.taller.backend.repository;

import com.taller.backend.entity.ConfiguracionEconomica;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConfiguracionEconomicaRepository extends JpaRepository<ConfiguracionEconomica, Long> {
    java.util.Optional<ConfiguracionEconomica> findFirstByVigenteDesdeLessThanEqualOrderByVigenteDesdeDesc(java.time.LocalDate fecha);
}
