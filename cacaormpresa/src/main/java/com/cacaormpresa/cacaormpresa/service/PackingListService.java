package com.cacaormpresa.cacaormpresa.service;

import com.cacaormpresa.cacaormpresa.dto.PackingListRequestDto;
import com.cacaormpresa.cacaormpresa.entity.PackingList;
import com.cacaormpresa.cacaormpresa.entity.PedidoVenta;
import com.cacaormpresa.cacaormpresa.exception.BusinessException;
import com.cacaormpresa.cacaormpresa.exception.ResourceNotFoundException;
import com.cacaormpresa.cacaormpresa.repository.PackingListRepository;
import com.cacaormpresa.cacaormpresa.repository.PedidoVentaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PackingListService {

    private final PackingListRepository packingListRepository;
    private final PedidoVentaRepository pedidoRepository;

    public PackingListService(PackingListRepository packingListRepository,
                              PedidoVentaRepository pedidoRepository) {
        this.packingListRepository = packingListRepository;
        this.pedidoRepository = pedidoRepository;
    }

    public List<PackingList> listarTodos() {
        return packingListRepository.findAll();
    }

    public PackingList obtenerPorId(Long id) {
        return packingListRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Packing List no encontrado con ID: " + id));
    }

    public PackingList obtenerPorPedido(Long pedidoId) {
        return packingListRepository.findByPedidoId(pedidoId)
                .orElseThrow(() -> new ResourceNotFoundException("Packing List no encontrado para pedido ID: " + pedidoId));
    }

    @Transactional
    public PackingList generarPackingList(PackingListRequestDto dto) {
        String codigo = dto.getCodigoPackingList().trim();
        if (packingListRepository.findByCodigoPackingList(codigo).isPresent()) {
            throw new BusinessException("Ya existe un Packing List con código: " + codigo);
        }

        PedidoVenta pedido = pedidoRepository.findById(dto.getPedidoId())
                .orElseThrow(() -> new ResourceNotFoundException("Pedido no encontrado con ID: " + dto.getPedidoId()));

        if (pedido.getEstadoPedido() != PedidoVenta.EstadoPedido.CONFIRMADO) {
            throw new BusinessException("Solo se puede generar Packing List para pedidos en estado CONFIRMADO (estado actual: "
                    + pedido.getEstadoPedido() + "). Confirme el pedido primero para reservar stock.");
        }

        if (packingListRepository.findByPedidoId(dto.getPedidoId()).isPresent()) {
            throw new BusinessException("El pedido '" + pedido.getNumeroPedido() + "' ya tiene un Packing List emitido");
        }

        if (dto.getPesoBrutoKg() < dto.getPesoNetoKg()) {
            throw new BusinessException("El peso bruto (" + dto.getPesoBrutoKg()
                    + " kg) no puede ser menor al peso neto (" + dto.getPesoNetoKg() + " kg)");
        }

        PackingList packing = new PackingList(
                codigo,
                pedido,
                dto.getFechaDespacho(),
                dto.getPuertoOrigen().trim(),
                dto.getPuertoDestino().trim(),
                dto.getNavieraBuque(),
                dto.getNumeroContenedor(),
                dto.getPrecintoAduanero(),
                dto.getTotalSacosYute(),
                dto.getPesoNetoKg(),
                dto.getPesoBrutoKg(),
                dto.getObservaciones()
        );

        pedido.setEstadoPedido(PedidoVenta.EstadoPedido.DESPACHADO);
        pedidoRepository.save(pedido);

        return packingListRepository.save(packing);
    }
}
