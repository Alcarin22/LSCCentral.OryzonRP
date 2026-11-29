package com.taller.backend.repository;

import com.taller.backend.entity.ReglaAscenso;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReglaAscensoRepository extends JpaRepository<ReglaAscenso, Long> {
    java.util.Optional<ReglaAscenso> findByOrigenId(Long origenId);
}
