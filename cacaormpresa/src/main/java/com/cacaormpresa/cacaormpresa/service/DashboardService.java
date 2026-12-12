package com.cacaormpresa.cacaormpresa.service;

import com.cacaormpresa.cacaormpresa.dto.DashboardSummaryDto;
import com.cacaormpresa.cacaormpresa.entity.LoteCacao;
import com.cacaormpresa.cacaormpresa.entity.PedidoVenta;
import com.cacaormpresa.cacaormpresa.repository.*;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.time.LocalDate;

@Service
public class DashboardService {

    private final LoteCacaoRepository loteRepository;
    private final PesajeGranosRepository pesajeGranosRepository;
    private final PesajePolvoRepository pesajePolvoRepository;
    private final PedidoVentaRepository pedidoRepository;
    private final MonitoreoFermentacionRepository monitoreoRepository;

    public DashboardService(LoteCacaoRepository loteRepository,
                            PesajeGranosRepository pesajeGranosRepository,
                            PesajePolvoRepository pesajePolvoRepository,
                            PedidoVentaRepository pedidoRepository,
                            MonitoreoFermentacionRepository monitoreoRepository) {
        this.loteRepository = loteRepository;
        this.pesajeGranosRepository = pesajeGranosRepository;
        this.pesajePolvoRepository = pesajePolvoRepository;
        this.pedidoRepository = pedidoRepository;
        this.monitoreoRepository = monitoreoRepository;
    }

    public DashboardSummaryDto obtenerResumenEjecutivo() { return obtenerResumenEjecutivo(null, null); }

    public DashboardSummaryDto obtenerResumenEjecutivo(LocalDate desde, LocalDate hasta) {
        DashboardSummaryDto dto = new DashboardSummaryDto();
        var lotes = loteRepository.findAll().stream().filter(l -> enRango(l.getFechaRecepcion(), desde, hasta)).toList();
        var granos = pesajeGranosRepository.findAll().stream().filter(p -> enRango(p.getFechaPesaje(), desde, hasta)).toList();
        var polvos = pesajePolvoRepository.findAll().stream().filter(p -> enRango(p.getFechaProcesamiento(), desde, hasta)).toList();
        var pedidos = pedidoRepository.findAll().stream().filter(p -> enRango(p.getFechaPedido(), desde, hasta)).toList();
        var alertas = monitoreoRepository.findByAlertaTemperaturaTrue().stream().filter(a -> enRango(a.getFechaRegistro(), desde, hasta)).toList();

        dto.setTotalCosechadoKg(lotes.stream().mapToDouble(LoteCacao::getPesoBabaKg).sum());
        dto.setTotalGranosSecosKg(granos.stream().mapToDouble(p -> p.getPesoGranosKg() == null ? 0 : p.getPesoGranosKg()).sum());
        dto.setStockDisponibleGranosKg(granos.stream().mapToDouble(p -> p.getStockDisponibleKg() == null ? 0 : p.getStockDisponibleKg()).sum());
        dto.setTotalPolvoCacaoKg(polvos.stream().mapToDouble(p -> p.getPesoPolvoCacaoKg() == null ? 0 : p.getPesoPolvoCacaoKg()).sum());
        dto.setStockDisponiblePolvoKg(polvos.stream().mapToDouble(p -> p.getStockDisponiblePolvoKg() == null ? 0 : p.getStockDisponiblePolvoKg()).sum());
        dto.setTotalExportadoKg(pedidos.stream().filter(p -> p.getEstadoPedido() == PedidoVenta.EstadoPedido.DESPACHADO).mapToDouble(p -> p.getCantidadKg() == null ? 0 : p.getCantidadKg()).sum());
        dto.setTotalVentasUsd(pedidos.stream().filter(p -> p.getEstadoPedido() == PedidoVenta.EstadoPedido.CONFIRMADO || p.getEstadoPedido() == PedidoVenta.EstadoPedido.DESPACHADO).mapToDouble(p -> p.getTotalUsd() == null ? 0 : p.getTotalUsd()).sum());
        dto.setLotesEnFermentacion(lotes.stream().filter(l -> l.getEstado() == LoteCacao.EstadoLote.EN_FERMENTACION).count());
        dto.setLotesEnSecado(lotes.stream().filter(l -> l.getEstado() == LoteCacao.EstadoLote.EN_SECADO).count());
        dto.setPedidosPendientes(pedidos.stream().filter(p -> p.getEstadoPedido() == PedidoVenta.EstadoPedido.PENDIENTE).count());
        dto.setAlertasTemperaturaActivas((long) alertas.size());

        // Distribución por variedad de cacao
        Map<String, Double> variedadMap = new HashMap<>();
        for (LoteCacao l : lotes) {
            variedadMap.merge(l.getVariedad(), l.getPesoBabaKg(), Double::sum);
        }
        dto.setDistribucionPorVariedad(variedadMap);

        // Exportaciones por país de destino
        Map<String, Double> paisMap = new HashMap<>();
        for (PedidoVenta p : pedidos) {
            if (p.getEstadoPedido() == PedidoVenta.EstadoPedido.DESPACHADO && p.getCliente() != null && p.getCliente().getPaisDestino() != null) {
                paisMap.merge(p.getCliente().getPaisDestino(), p.getCantidadKg(), Double::sum);
            }
        }
        dto.setExportacionesPorPais(paisMap);

        return dto;
    }

    private boolean enRango(LocalDate fecha, LocalDate desde, LocalDate hasta) {
        return fecha != null && (desde == null || !fecha.isBefore(desde)) && (hasta == null || !fecha.isAfter(hasta));
    }
}
