package com.taller.backend.repository;

import com.taller.backend.entity.Fichaje;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface FichajeRepository extends JpaRepository<Fichaje, Long> {

    long countByFechaHoraSalidaIsNull();

    Optional<Fichaje> findFirstByFechaHoraSalidaIsNullOrderByFechaHoraEntradaAsc();


    Optional<Fichaje> findFirstByEmpleadoIdAndFechaHoraSalidaIsNullOrderByFechaHoraEntradaDesc(
            Long empleadoId
    );

    Optional<Fichaje> findFirstByEmpleadoIdAndFechaHoraSalidaIsNotNullOrderByFechaHoraEntradaDesc(
            Long empleadoId
    );

    List<Fichaje> findByEmpleadoIdAndFechaHoraEntradaBetween(
            Long empleadoId,
            LocalDateTime inicio,
            LocalDateTime fin
    );

    List<Fichaje> findByFechaHoraEntradaBetweenOrderByFechaHoraEntradaDesc(
            LocalDateTime inicio,
            LocalDateTime fin
    );

    List<Fichaje> findAllByOrderByFechaHoraEntradaDesc();

    List<Fichaje> findAllByEmpleadoId(Long empleadoId);

    @Query("""
        SELECT f FROM Fichaje f WHERE f.empleado.id = :empleadoId
          AND f.fechaHoraEntrada < :fin
          AND (f.fechaHoraSalida IS NULL OR f.fechaHoraSalida > :inicio)
        """)
    List<Fichaje> buscarTurnosSolapados(@Param("empleadoId") Long empleadoId,
                                       @Param("inicio") LocalDateTime inicio,
                                       @Param("fin") LocalDateTime fin);
}