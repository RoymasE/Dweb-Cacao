package com.cacaormpresa.cacaormpresa.repository;

import com.cacaormpresa.cacaormpresa.entity.PesajeSeccionGranos;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PesajeGranosRepository extends JpaRepository<PesajeSeccionGranos, Long> {
    Optional<PesajeSeccionGranos> findByLoteId(Long loteId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM PesajeSeccionGranos p WHERE p.stockDisponibleKg > 0 ORDER BY p.fechaPesaje ASC, p.id ASC")
    List<PesajeSeccionGranos> findDisponiblesForUpdate();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM PesajeSeccionGranos p ORDER BY p.fechaPesaje DESC, p.id DESC")
    List<PesajeSeccionGranos> findAllOrderByRecienteForUpdate();

    @Query("SELECT COALESCE(SUM(p.pesoGranosKg), 0.0) FROM PesajeSeccionGranos p")
    Double sumTotalGranosKg();

    @Query("SELECT COALESCE(SUM(p.stockDisponibleKg), 0.0) FROM PesajeSeccionGranos p")
    Double sumStockDisponibleGranosKg();
}
