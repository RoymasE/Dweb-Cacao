package com.cacaormpresa.cacaormpresa.service;

import com.cacaormpresa.cacaormpresa.dto.BalanceMasaDto;
import com.cacaormpresa.cacaormpresa.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BalanceService {

    private final LoteCacaoRepository loteRepository;
    private final PesajeGranosRepository pesajeGranosRepository;
    private final PesajePolvoRepository pesajePolvoRepository;
    private final PedidoVentaRepository pedidoRepository;

    public BalanceService(LoteCacaoRepository loteRepository,
                          PesajeGranosRepository pesajeGranosRepository,
                          PesajePolvoRepository pesajePolvoRepository,
                          PedidoVentaRepository pedidoRepository) {
        this.loteRepository = loteRepository;
        this.pesajeGranosRepository = pesajeGranosRepository;
        this.pesajePolvoRepository = pesajePolvoRepository;
        this.pedidoRepository = pedidoRepository;
    }

    @Transactional(readOnly = true)
    public BalanceMasaDto calcularBalanceIntegral() {
        double totalCosechado = round2(loteRepository.sumTotalPesoCosechadoKg());
        double babaConSecadoYPesaje = round2(loteRepository.sumPesoBabaDeLotesSecadosKg());
        double enFermentacionOSecado = round2(Math.max(0.0, totalCosechado - babaConSecadoYPesaje));

        double totalGranosSecos = round2(pesajeGranosRepository.sumTotalGranosKg());
        double stockDisponibleGranos = round2(pesajeGranosRepository.sumStockDisponibleGranosKg());
        double totalMateriaPrimaProcesada = round2(pesajePolvoRepository.sumTotalMateriaPrimaKg());
        double totalPolvo = round2(pesajePolvoRepository.sumTotalPolvoCacaoKg());
        double stockDisponiblePolvo = round2(pesajePolvoRepository.sumStockDisponiblePolvoKg());
        double totalManteca = round2(pesajePolvoRepository.sumTotalMantecaKg());
        double totalExportado = round2(pedidoRepository.sumTotalExportadoKg());
        double totalComprometidoYExportado = round2(pedidoRepository.sumTotalComprometidoYExportadoKg());

        // Mermas reales: evaporación solo sobre lotes ya secados/pesados + cascarilla/merma de molienda
        double mermaSecado = round2(Math.max(0.0, babaConSecadoYPesaje - totalGranosSecos));
        double mermaProcesamiento = round2(Math.max(0.0, totalMateriaPrimaProcesada - totalPolvo - totalManteca));
        double totalMermasPerdidas = round2(mermaSecado + mermaProcesamiento);

        // Rendimiento físico real grano seco / cacao en baba de lotes completados (~38% - 42% estándar)
        double rendimiento = (babaConSecadoYPesaje > 0)
                ? round2((totalGranosSecos / babaConSecadoYPesaje) * 100.0)
                : 0.0;

        // Inventario físico restante (granos disponibles + polvo disponible + manteca + baba en fermentación/secado)
        double enAlmacenYProceso = round2(Math.max(0.0,
                enFermentacionOSecado + stockDisponibleGranos + stockDisponiblePolvo + totalManteca));
        double reservadoPorDespachar = round2(Math.max(0.0, totalComprometidoYExportado - totalExportado));

        String verificacion = String.format(
                "Ecuación Física (HU-09/10): Cosechado (%.2f kg) = En Proceso/Almacén (%.2f kg) + Reservado (%.2f kg) + Exportado (%.2f kg) + Mermas (%.2f kg)",
                totalCosechado, enAlmacenYProceso, reservadoPorDespachar, totalExportado, totalMermasPerdidas
        );

        return new BalanceMasaDto(
                totalCosechado,
                totalGranosSecos,
                totalMateriaPrimaProcesada,
                totalPolvo,
                totalManteca,
                totalExportado,
                totalMermasPerdidas,
                rendimiento,
                verificacion
        );
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
