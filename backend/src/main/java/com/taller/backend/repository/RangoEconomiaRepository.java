package com.taller.backend.repository;

import com.taller.backend.entity.RangoEconomia;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RangoEconomiaRepository extends JpaRepository<RangoEconomia, Long> {
    java.util.Optional<RangoEconomia> findFirstByRangoIdAndVigenteDesdeLessThanEqualOrderByVigenteDesdeDesc(Long rangoId, java.time.LocalDate fecha);
}
