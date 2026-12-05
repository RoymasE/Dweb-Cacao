package com.cacaormpresa.cacaormpresa.service;

import com.cacaormpresa.cacaormpresa.dto.SecadoRequestDto;
import com.cacaormpresa.cacaormpresa.entity.ControlSecado;
import com.cacaormpresa.cacaormpresa.entity.LoteCacao;
import com.cacaormpresa.cacaormpresa.exception.BusinessException;
import com.cacaormpresa.cacaormpresa.exception.ResourceNotFoundException;
import com.cacaormpresa.cacaormpresa.repository.ControlSecadoRepository;
import com.cacaormpresa.cacaormpresa.repository.LoteCacaoRepository;
import com.cacaormpresa.cacaormpresa.repository.MonitoreoFermentacionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SecadoService {

    private final ControlSecadoRepository controlSecadoRepository;
    private final LoteCacaoRepository loteRepository;
    private final MonitoreoFermentacionRepository monitoreoRepository;

    public SecadoService(ControlSecadoRepository controlSecadoRepository,
                         LoteCacaoRepository loteRepository,
                         MonitoreoFermentacionRepository monitoreoRepository) {
        this.controlSecadoRepository = controlSecadoRepository;
        this.loteRepository = loteRepository;
        this.monitoreoRepository = monitoreoRepository;
    }

    public List<ControlSecado> listarTodos() {
        return controlSecadoRepository.findAll();
    }

    public ControlSecado obtenerPorLote(Long loteId) {
        return controlSecadoRepository.findByLoteId(loteId)
                .orElseThrow(() -> new ResourceNotFoundException("Control de secado no encontrado para lote con ID: " + loteId));
    }

    @Transactional
    public ControlSecado registrarSecado(SecadoRequestDto dto) {
        LoteCacao lote = loteRepository.findById(dto.getLoteId())
                .orElseThrow(() -> new ResourceNotFoundException("Lote no encontrado con ID: " + dto.getLoteId()));

        if (lote.getEstado() == LoteCacao.EstadoLote.EN_ALMACEN_GRANOS ||
            lote.getEstado() == LoteCacao.EstadoLote.EN_PROCESAMIENTO ||
            lote.getEstado() == LoteCacao.EstadoLote.FINALIZADO) {
            throw new BusinessException("El lote '" + lote.getCodigoLote()
                    + "' ya pasó a almacén/procesamiento y no puede modificar su control de secado (estado: " + lote.getEstado() + ")");
        }

        long diasFermentados = monitoreoRepository.countByLoteId(dto.getLoteId());
        if (diasFermentados < 4 && lote.getEstado() != LoteCacao.EstadoLote.FERMENTADO) {
            throw new BusinessException("Restricción (HU-06/07): No se permite enviar un lote a secado sin haber " +
                    "completado el periodo de fermentación (mínimo 4 días de control registrados).");
        }

        if (dto.getHumedadPorcentaje() <= 0.0 || dto.getHumedadPorcentaje() > 100.0) {
            throw new BusinessException("El porcentaje de humedad debe ser mayor que 0% y menor o igual a 100%");
        }

        if (dto.getPesoSecoKg() > lote.getPesoBabaKg()) {
            throw new BusinessException("El peso seco (" + dto.getPesoSecoKg()
                    + " kg) no puede exceder el peso inicial en baba (" + lote.getPesoBabaKg() + " kg)");
        }

        if (dto.getFechaFin() != null && dto.getFechaFin().isBefore(dto.getFechaInicio())) {
            throw new BusinessException("La fecha de fin de secado no puede ser anterior a la fecha de inicio");
        }

        if (dto.getDiasSecado() != null && dto.getDiasSecado() < 0) {
            throw new BusinessException("Los días de secado no pueden ser negativos");
        }

        ControlSecado secado = controlSecadoRepository.findByLoteId(dto.getLoteId())
                .orElse(new ControlSecado());

        secado.setLote(lote);
        secado.setFechaInicio(dto.getFechaInicio());
        secado.setFechaFin(dto.getFechaFin());
        secado.setHumedadPorcentaje(dto.getHumedadPorcentaje());
        secado.setPesoSecoKg(dto.getPesoSecoKg());
        secado.setDiasSecado(dto.getDiasSecado());
        secado.setObservaciones(dto.getObservaciones());
        secado.setHumedadOptimaAlcanzada(dto.getHumedadPorcentaje() > 0.0 && dto.getHumedadPorcentaje() <= 7.5);

        if (secado.getHumedadOptimaAlcanzada()) {
            lote.setEstado(LoteCacao.EstadoLote.SECADO_COMPLETO);
        } else {
            lote.setEstado(LoteCacao.EstadoLote.EN_SECADO);
        }
        loteRepository.save(lote);

        return controlSecadoRepository.save(secado);
    }
}
