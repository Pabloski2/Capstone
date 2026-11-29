package com.financialbeacon.repository;

import com.financialbeacon.model.AporteMeta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface AporteMetaRepository extends JpaRepository<AporteMeta, Long> {
    List<AporteMeta> findByUserIdAndFechaBetween(Long userId, LocalDate desde, LocalDate hasta);
    void deleteByMetaId(Long metaId);
    void deleteByUserId(Long userId);
}
