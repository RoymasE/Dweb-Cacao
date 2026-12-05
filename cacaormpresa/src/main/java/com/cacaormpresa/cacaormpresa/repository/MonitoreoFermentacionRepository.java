package com.cacaormpresa.cacaormpresa.repository;

import com.cacaormpresa.cacaormpresa.entity.MonitoreoFermentacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MonitoreoFermentacionRepository extends JpaRepository<MonitoreoFermentacion, Long> {
    List<MonitoreoFermentacion> findAllByOrderByIdDesc();
    List<MonitoreoFermentacion> findByLoteIdOrderByDiaNumeroAsc(Long loteId);
    List<MonitoreoFermentacion> findByAlertaTemperaturaTrue();
    boolean existsByLoteIdAndDiaNumero(Long loteId, Integer diaNumero);
    Long countByLoteId(Long loteId);

    @Query("SELECT COUNT(m) FROM MonitoreoFermentacion m WHERE m.alertaTemperatura = true AND m.lote.estado = com.cacaormpresa.cacaormpresa.entity.LoteCacao$EstadoLote.EN_FERMENTACION")
    Long countAlertasActivas();
}
