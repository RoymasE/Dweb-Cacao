package com.cacaormpresa.cacaormpresa.service;

import com.cacaormpresa.cacaormpresa.dto.FermentacionRequestDto;
import com.cacaormpresa.cacaormpresa.entity.CajonFermentacion;
import com.cacaormpresa.cacaormpresa.entity.LoteCacao;
import com.cacaormpresa.cacaormpresa.entity.MonitoreoFermentacion;
import com.cacaormpresa.cacaormpresa.exception.BusinessException;
import com.cacaormpresa.cacaormpresa.exception.ResourceNotFoundException;
import com.cacaormpresa.cacaormpresa.repository.CajonRepository;
import com.cacaormpresa.cacaormpresa.repository.LoteCacaoRepository;
import com.cacaormpresa.cacaormpresa.repository.MonitoreoFermentacionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FermentacionService {

    private final MonitoreoFermentacionRepository monitoreoRepository;
    private final LoteCacaoRepository loteRepository;
    private final CajonRepository cajonRepository;

    public FermentacionService(MonitoreoFermentacionRepository monitoreoRepository,
                               LoteCacaoRepository loteRepository,
                               CajonRepository cajonRepository) {
        this.monitoreoRepository = monitoreoRepository;
        this.loteRepository = loteRepository;
        this.cajonRepository = cajonRepository;
    }

    public List<MonitoreoFermentacion> listarTodos() {
        return monitoreoRepository.findAllByOrderByIdDesc();
    }

    public List<MonitoreoFermentacion> listarPorLote(Long loteId) {
        if (!loteRepository.existsById(loteId)) {
            throw new ResourceNotFoundException("Lote de cacao no encontrado con ID: " + loteId);
        }
        return monitoreoRepository.findByLoteIdOrderByDiaNumeroAsc(loteId);
    }

    public List<MonitoreoFermentacion> listarAlertasTemperatura() {
        return monitoreoRepository.findByAlertaTemperaturaTrue();
    }

    @Transactional
    public MonitoreoFermentacion registrarMonitoreoDiario(FermentacionRequestDto dto) {
        LoteCacao lote = loteRepository.findById(dto.getLoteId())
                .orElseThrow(() -> new ResourceNotFoundException("Lote de cacao no encontrado con ID: " + dto.getLoteId()));

        if (lote.getEstado() != LoteCacao.EstadoLote.RECEPCIONADO &&
            lote.getEstado() != LoteCacao.EstadoLote.EN_FERMENTACION) {
            throw new BusinessException("El lote '" + lote.getCodigoLote()
                    + "' ya completó o superó la etapa de fermentación (estado actual: " + lote.getEstado() + ")");
        }

        if (monitoreoRepository.existsByLoteIdAndDiaNumero(dto.getLoteId(), dto.getDiaNumero())) {
            throw new BusinessException("Ya existe un monitoreo registrado para el día "
                    + dto.getDiaNumero() + " del lote '" + lote.getCodigoLote() + "'");
        }

        if (dto.getTemperaturaCelsius() < 0.0 || dto.getTemperaturaCelsius() > 100.0) {
            throw new BusinessException("La temperatura debe estar entre 0°C y 100°C");
        }

        lote.setEstado(LoteCacao.EstadoLote.EN_FERMENTACION);
        loteRepository.save(lote);

        MonitoreoFermentacion monitoreo = new MonitoreoFermentacion(
                lote,
                dto.getDiaNumero(),
                dto.getFechaRegistro(),
                dto.getTemperaturaCelsius(),
                Boolean.TRUE.equals(dto.getVolteoRealizado()),
                dto.getObservaciones()
        );

        return monitoreoRepository.save(monitoreo);
    }

    @Transactional
    public LoteCacao completarFermentacion(Long loteId) {
        LoteCacao lote = loteRepository.findById(loteId)
                .orElseThrow(() -> new ResourceNotFoundException("Lote no encontrado con ID: " + loteId));

        if (lote.getEstado() != LoteCacao.EstadoLote.EN_FERMENTACION) {
            throw new BusinessException("Solo se puede completar la fermentación de lotes en estado EN_FERMENTACION (estado actual: "
                    + lote.getEstado() + ")");
        }

        long registros = monitoreoRepository.countByLoteId(loteId);
        if (registros < 4) {
            throw new BusinessException("Restricción Técnica (RF-07): Se requieren mínimo 4 días de control " +
                    "de fermentación para pasar el lote a secado (días registrados: " + registros + ")");
        }

        lote.setEstado(LoteCacao.EstadoLote.FERMENTADO);

        if (lote.getCajon() != null && lote.getCajon().getEstado() == CajonFermentacion.EstadoCajon.EN_FERMENTACION) {
            CajonFermentacion cajon = lote.getCajon();
            cajon.setEstado(CajonFermentacion.EstadoCajon.DISPONIBLE);
            cajonRepository.save(cajon);
        }

        return loteRepository.save(lote);
    }
}
