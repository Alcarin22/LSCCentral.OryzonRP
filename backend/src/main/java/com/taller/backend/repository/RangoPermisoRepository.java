package com.taller.backend.repository;

import com.taller.backend.entity.RangoPermiso;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RangoPermisoRepository extends JpaRepository<RangoPermiso, Long> { java.util.List<RangoPermiso> findByRangoId(Long rangoId); }
