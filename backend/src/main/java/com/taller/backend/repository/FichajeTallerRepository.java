package com.taller.backend.repository;

import com.taller.backend.entity.FichajeTaller;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FichajeTallerRepository extends JpaRepository<FichajeTaller, Long> {
    Optional<FichajeTaller> findFirstByFechaHoraCierreIsNullOrderByFechaHoraAperturaDesc();
    Optional<FichajeTaller> findFirstByOrderByFechaHoraAperturaDesc();

    @Query("""
            SELECT f FROM FichajeTaller f
            WHERE f.fechaHoraApertura < :fin
              AND (f.fechaHoraCierre IS NULL OR f.fechaHoraCierre > :inicio)
            ORDER BY f.fechaHoraApertura ASC
            """)
    List<FichajeTaller> buscarAperturasSolapadas(@Param("inicio") LocalDateTime inicio,
                                                @Param("fin") LocalDateTime fin);
}
