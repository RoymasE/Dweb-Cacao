package com.cacaormpresa.cacaormpresa.service;

import com.cacaormpresa.cacaormpresa.dto.PesajeGranosRequestDto;
import com.cacaormpresa.cacaormpresa.dto.PesajePolvoRequestDto;
import com.cacaormpresa.cacaormpresa.entity.LoteCacao;
import com.cacaormpresa.cacaormpresa.entity.PesajeSeccionGranos;
import com.cacaormpresa.cacaormpresa.entity.PesajeSeccionPolvo;
import com.cacaormpresa.cacaormpresa.exception.BusinessException;
import com.cacaormpresa.cacaormpresa.exception.ResourceNotFoundException;
import com.cacaormpresa.cacaormpresa.repository.ControlSecadoRepository;
import com.cacaormpresa.cacaormpresa.repository.LoteCacaoRepository;
import com.cacaormpresa.cacaormpresa.repository.PesajeGranosRepository;
import com.cacaormpresa.cacaormpresa.repository.PesajePolvoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PesajeService {

    private final PesajeGranosRepository pesajeGranosRepository;
    private final PesajePolvoRepository pesajePolvoRepository;
    private final LoteCacaoRepository loteRepository;
    private final ControlSecadoRepository controlSecadoRepository;

    public PesajeService(PesajeGranosRepository pesajeGranosRepository,
                         PesajePolvoRepository pesajePolvoRepository,
                         LoteCacaoRepository loteRepository,
                         ControlSecadoRepository controlSecadoRepository) {
        this.pesajeGranosRepository = pesajeGranosRepository;
        this.pesajePolvoRepository = pesajePolvoRepository;
        this.loteRepository = loteRepository;
        this.controlSecadoRepository = controlSecadoRepository;
    }

    // ====== SECCIÓN 1: GRANOS FERMENTADOS Y SECOS ======

    public List<PesajeSeccionGranos> listarPesajesGranos() {
        return pesajeGranosRepository.findAll();
    }

    public PesajeSeccionGranos obtenerPesajeGranosPorLote(Long loteId) {
        return pesajeGranosRepository.findByLoteId(loteId)
                .orElseThrow(() -> new ResourceNotFoundException("Pesaje de granos no encontrado para lote ID: " + loteId));
    }

    @Transactional
    public PesajeSeccionGranos registrarPesajeGranos(PesajeGranosRequestDto dto) {
        LoteCacao lote = loteRepository.findById(dto.getLoteId())
                .orElseThrow(() -> new ResourceNotFoundException("Lote no encontrado con ID: " + dto.getLoteId()));

        if (pesajeGranosRepository.findByLoteId(dto.getLoteId()).isPresent()) {
            throw new BusinessException("El lote ID " + dto.getLoteId() + " ya tiene un registro de pesaje en Sección 1");
        }

        boolean secadoValido = lote.getEstado() == LoteCacao.EstadoLote.SECADO_COMPLETO
                || controlSecadoRepository.findByLoteId(dto.getLoteId())
                .map(c -> Boolean.TRUE.equals(c.getHumedadOptimaAlcanzada()))
                .orElse(false);

        if (!secadoValido) {
            throw new BusinessException("El lote '" + lote.getCodigoLote()
                    + "' debe completar el secado con humedad óptima (<= 7.5%) antes de ingresar a Sección 1 (estado actual: "
                    + lote.getEstado() + ")");
        }

        if (dto.getPesoGranosKg() > lote.getPesoBabaKg()) {
            throw new BusinessException("El peso en granos secos (" + dto.getPesoGranosKg()
                    + " kg) no puede exceder el peso inicial en baba (" + lote.getPesoBabaKg() + " kg)");
        }

        PesajeSeccionGranos pesaje = new PesajeSeccionGranos(
                lote,
                dto.getFechaPesaje(),
                dto.getPesoGranosKg(),
                dto.getCalidadGrado(),
                dto.getObservaciones()
        );

        lote.setEstado(LoteCacao.EstadoLote.EN_ALMACEN_GRANOS);
        loteRepository.save(lote);

        return pesajeGranosRepository.save(pesaje);
    }

    // ====== SECCIÓN 2: POLVO DE CACAO Y DERIVADOS ======

    public List<PesajeSeccionPolvo> listarPesajesPolvo() {
        return pesajePolvoRepository.findAll();
    }

    public List<PesajeSeccionPolvo> listarPesajesPolvoPorLote(Long loteId) {
        return pesajePolvoRepository.findByLoteOrigenId(loteId);
    }

    @Transactional
    public PesajeSeccionPolvo registrarPesajePolvo(PesajePolvoRequestDto dto) {
        LoteCacao loteOrigen = loteRepository.findById(dto.getLoteOrigenId())
                .orElseThrow(() -> new ResourceNotFoundException("Lote de origen no encontrado con ID: " + dto.getLoteOrigenId()));

        double sumaDerivados = dto.getPesoPolvoCacaoKg() + dto.getPesoMantecaCacaoKg() + dto.getPesoCascarillaMermaKg();
        if (sumaDerivados > dto.getPesoMateriaPrimaKg() + 0.01) {
            throw new BusinessException("Balance de masa inválido: la suma de polvo + manteca + cascarilla ("
                    + sumaDerivados + " kg) excede la materia prima ingresada (" + dto.getPesoMateriaPrimaKg() + " kg)");
        }

        // Exigir y descontar materia prima del stock real en Sección 1 (transacción ACID)
        PesajeSeccionGranos pesajeGranos = pesajeGranosRepository.findByLoteId(dto.getLoteOrigenId())
                .orElseThrow(() -> new BusinessException("El lote '" + loteOrigen.getCodigoLote()
                        + "' no cuenta con stock registrado en Sección 1 (Granos) para procesar en molienda"));

        if (pesajeGranos.getStockDisponibleKg() < dto.getPesoMateriaPrimaKg()) {
            throw new BusinessException("Stock insuficiente en Sección 1 para procesar molienda. Stock disponible: "
                    + pesajeGranos.getStockDisponibleKg() + " kg, requerido: " + dto.getPesoMateriaPrimaKg() + " kg");
        }

        pesajeGranos.setStockDisponibleKg(
                Math.round((pesajeGranos.getStockDisponibleKg() - dto.getPesoMateriaPrimaKg()) * 100.0) / 100.0
        );
        pesajeGranosRepository.save(pesajeGranos);

        PesajeSeccionPolvo pesajePolvo = new PesajeSeccionPolvo(
                loteOrigen,
                dto.getFechaProcesamiento(),
                dto.getPesoMateriaPrimaKg(),
                dto.getPesoPolvoCacaoKg(),
                dto.getPesoMantecaCacaoKg(),
                dto.getPesoCascarillaMermaKg(),
                dto.getObservaciones()
        );

        loteOrigen.setEstado(LoteCacao.EstadoLote.EN_PROCESAMIENTO);
        loteRepository.save(loteOrigen);

        return pesajePolvoRepository.save(pesajePolvo);
    }
}
