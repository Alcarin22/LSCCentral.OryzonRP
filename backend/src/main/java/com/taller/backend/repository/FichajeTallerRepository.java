package com.taller.backend.repository;

import com.taller.backend.entity.FichajeTaller;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface FichajeTallerRepository extends JpaRepository<FichajeTaller, Long> {
    Optional<FichajeTaller> findFirstByFechaHoraCierreIsNullOrderByFechaHoraAperturaDesc();
    Optional<FichajeTaller> findFirstByOrderByFechaHoraAperturaDesc();
}
