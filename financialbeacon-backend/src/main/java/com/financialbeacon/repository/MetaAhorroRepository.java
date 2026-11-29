package com.financialbeacon.repository;

import com.financialbeacon.model.MetaAhorro;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MetaAhorroRepository extends JpaRepository<MetaAhorro, Long> {
    List<MetaAhorro> findByUserIdOrderByIdDesc(Long userId);
    Optional<MetaAhorro> findByIdAndUserId(Long id, Long userId);
    long countByUserId(Long userId);
    void deleteByUserId(Long userId);
}
