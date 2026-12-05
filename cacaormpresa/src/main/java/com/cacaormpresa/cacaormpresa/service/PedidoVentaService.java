package com.cacaormpresa.cacaormpresa.service;

import com.cacaormpresa.cacaormpresa.dto.PedidoRequestDto;
import com.cacaormpresa.cacaormpresa.entity.Cliente;
import com.cacaormpresa.cacaormpresa.entity.PedidoVenta;
import com.cacaormpresa.cacaormpresa.entity.PesajeSeccionGranos;
import com.cacaormpresa.cacaormpresa.entity.PesajeSeccionPolvo;
import com.cacaormpresa.cacaormpresa.exception.BusinessException;
import com.cacaormpresa.cacaormpresa.exception.ResourceNotFoundException;
import com.cacaormpresa.cacaormpresa.repository.ClienteRepository;
import com.cacaormpresa.cacaormpresa.repository.PedidoVentaRepository;
import com.cacaormpresa.cacaormpresa.repository.PesajeGranosRepository;
import com.cacaormpresa.cacaormpresa.repository.PesajePolvoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PedidoVentaService {

    private final PedidoVentaRepository pedidoRepository;
    private final ClienteRepository clienteRepository;
    private final PesajeGranosRepository pesajeGranosRepository;
    private final PesajePolvoRepository pesajePolvoRepository;

    public PedidoVentaService(PedidoVentaRepository pedidoRepository,
                              ClienteRepository clienteRepository,
                              PesajeGranosRepository pesajeGranosRepository,
                              PesajePolvoRepository pesajePolvoRepository) {
        this.pedidoRepository = pedidoRepository;
        this.clienteRepository = clienteRepository;
        this.pesajeGranosRepository = pesajeGranosRepository;
        this.pesajePolvoRepository = pesajePolvoRepository;
    }

    public List<PedidoVenta> listarTodos() {
        return pedidoRepository.findAll();
    }

    public List<PedidoVenta> listarPorEstado(PedidoVenta.EstadoPedido estado) {
        return pedidoRepository.findByEstadoPedido(estado);
    }

    public PedidoVenta obtenerPorId(Long id) {
        return pedidoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido no encontrado con ID: " + id));
    }

    @Transactional
    public PedidoVenta crearPedido(PedidoRequestDto dto) {
        String numeroPedido = dto.getNumeroPedido().trim();
        if (pedidoRepository.findByNumeroPedido(numeroPedido).isPresent()) {
            throw new BusinessException("Ya existe un pedido registrado con el número: " + numeroPedido);
        }

        Cliente cliente = clienteRepository.findById(dto.getClienteId())
                .orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado con ID: " + dto.getClienteId()));

        if (!Boolean.TRUE.equals(cliente.getActivo())) {
            throw new BusinessException("El cliente '" + cliente.getNombreEmpresa() + "' se encuentra inactivo");
        }

        // Validar disponibilidad de stock en la sección elegida
        if (dto.getSeccionProducto() == PedidoVenta.SeccionProducto.SECCION_1_GRANOS) {
            Double stockDisponible = pesajeGranosRepository.sumStockDisponibleGranosKg();
            if (stockDisponible < dto.getCantidadKg()) {
                throw new BusinessException("Restricción (HU-10): Stock insuficiente en Sección 1 (Granos). " +
                        "Stock disponible: " + stockDisponible + " kg, solicitado: " + dto.getCantidadKg() + " kg");
            }
        } else if (dto.getSeccionProducto() == PedidoVenta.SeccionProducto.SECCION_2_POLVO) {
            Double stockDisponible = pesajePolvoRepository.sumStockDisponiblePolvoKg();
            if (stockDisponible < dto.getCantidadKg()) {
                throw new BusinessException("Restricción (HU-10): Stock insuficiente en Sección 2 (Polvo). " +
                        "Stock disponible: " + stockDisponible + " kg, solicitado: " + dto.getCantidadKg() + " kg");
            }
        }

        PedidoVenta pedido = new PedidoVenta(
                numeroPedido,
                cliente,
                dto.getFechaPedido(),
                dto.getSeccionProducto(),
                dto.getCantidadKg(),
                dto.getPrecioUnitarioUsd(),
                dto.getDestinoFinal(),
                dto.getNotas()
        );

        return pedidoRepository.save(pedido);
    }

    @Transactional
    public PedidoVenta confirmarPedido(Long pedidoId) {
        PedidoVenta pedido = obtenerPorId(pedidoId);

        if (pedido.getEstadoPedido() != PedidoVenta.EstadoPedido.PENDIENTE) {
            throw new BusinessException("Solo se pueden confirmar pedidos en estado PENDIENTE (estado actual: "
                    + pedido.getEstadoPedido() + ")");
        }

        // Descontar stock real con bloqueo pesimista FIFO (transacción ACID)
        if (pedido.getSeccionProducto() == PedidoVenta.SeccionProducto.SECCION_1_GRANOS) {
            double porDescontar = pedido.getCantidadKg();
            List<PesajeSeccionGranos> granos = pesajeGranosRepository.findDisponiblesForUpdate();
            for (PesajeSeccionGranos g : granos) {
                double disponible = g.getStockDisponibleKg();
                if (disponible >= porDescontar) {
                    g.setStockDisponibleKg(round2(disponible - porDescontar));
                    pesajeGranosRepository.save(g);
                    porDescontar = 0;
                    break;
                } else {
                    porDescontar = round2(porDescontar - disponible);
                    g.setStockDisponibleKg(0.0);
                    pesajeGranosRepository.save(g);
                }
            }
            if (porDescontar > 0.001) {
                throw new BusinessException("Stock insuficiente en Sección 1 para confirmar venta");
            }
        } else {
            double porDescontar = pedido.getCantidadKg();
            List<PesajeSeccionPolvo> polvos = pesajePolvoRepository.findDisponiblesForUpdate();
            for (PesajeSeccionPolvo p : polvos) {
                double disponible = p.getStockDisponiblePolvoKg();
                if (disponible >= porDescontar) {
                    p.setStockDisponiblePolvoKg(round2(disponible - porDescontar));
                    pesajePolvoRepository.save(p);
                    porDescontar = 0;
                    break;
                } else {
                    porDescontar = round2(porDescontar - disponible);
                    p.setStockDisponiblePolvoKg(0.0);
                    pesajePolvoRepository.save(p);
                }
            }
            if (porDescontar > 0.001) {
                throw new BusinessException("Stock insuficiente en Sección 2 para confirmar venta");
            }
        }

        pedido.setEstadoPedido(PedidoVenta.EstadoPedido.CONFIRMADO);
        return pedidoRepository.save(pedido);
    }

    @Transactional
    public PedidoVenta cancelarPedido(Long pedidoId) {
        PedidoVenta pedido = obtenerPorId(pedidoId);

        if (pedido.getEstadoPedido() == PedidoVenta.EstadoPedido.DESPACHADO) {
            throw new BusinessException("No se puede cancelar un pedido que ya fue DESPACHADO");
        }
        if (pedido.getEstadoPedido() == PedidoVenta.EstadoPedido.CANCELADO) {
            throw new BusinessException("El pedido ya se encuentra CANCELADO");
        }

        // Si ya estaba CONFIRMADO, restaurar el stock previamente descontado
        if (pedido.getEstadoPedido() == PedidoVenta.EstadoPedido.CONFIRMADO) {
            double porRestaurar = pedido.getCantidadKg();
            if (pedido.getSeccionProducto() == PedidoVenta.SeccionProducto.SECCION_1_GRANOS) {
                List<PesajeSeccionGranos> granos = pesajeGranosRepository.findAllOrderByRecienteForUpdate();
                for (PesajeSeccionGranos g : granos) {
                    double capacidadLibre = round2(g.getPesoGranosKg() - g.getStockDisponibleKg());
                    if (capacidadLibre > 0) {
                        double agregar = Math.min(capacidadLibre, porRestaurar);
                        g.setStockDisponibleKg(round2(g.getStockDisponibleKg() + agregar));
                        pesajeGranosRepository.save(g);
                        porRestaurar = round2(porRestaurar - agregar);
                        if (porRestaurar <= 0.001) break;
                    }
                }
            } else {
                List<PesajeSeccionPolvo> polvos = pesajePolvoRepository.findAllOrderByRecienteForUpdate();
                for (PesajeSeccionPolvo p : polvos) {
                    double capacidadLibre = round2(p.getPesoPolvoCacaoKg() - p.getStockDisponiblePolvoKg());
                    if (capacidadLibre > 0) {
                        double agregar = Math.min(capacidadLibre, porRestaurar);
                        p.setStockDisponiblePolvoKg(round2(p.getStockDisponiblePolvoKg() + agregar));
                        pesajePolvoRepository.save(p);
                        porRestaurar = round2(porRestaurar - agregar);
                        if (porRestaurar <= 0.001) break;
                    }
                }
            }
        }

        pedido.setEstadoPedido(PedidoVenta.EstadoPedido.CANCELADO);
        return pedidoRepository.save(pedido);
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
