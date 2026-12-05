package com.cacaormpresa.cacaormpresa.service;

import com.cacaormpresa.cacaormpresa.entity.CajonFermentacion;
import com.cacaormpresa.cacaormpresa.exception.BusinessException;
import com.cacaormpresa.cacaormpresa.exception.ResourceNotFoundException;
import com.cacaormpresa.cacaormpresa.repository.CajonRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CajonService {

    private final CajonRepository cajonRepository;

    public CajonService(CajonRepository cajonRepository) {
        this.cajonRepository = cajonRepository;
    }

    public List<CajonFermentacion> listarTodos() {
        return cajonRepository.findAll();
    }

    public List<CajonFermentacion> listarDisponibles() {
        return cajonRepository.findByEstado(CajonFermentacion.EstadoCajon.DISPONIBLE);
    }

    public CajonFermentacion obtenerPorId(Long id) {
        return cajonRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cajón de fermentación no encontrado con ID: " + id));
    }

    @Transactional
    public CajonFermentacion crear(CajonFermentacion cajon) {
        String codigo = cajon.getCodigoCajon().trim();
        if (cajonRepository.findByCodigoCajon(codigo).isPresent()) {
            throw new BusinessException("Ya existe un cajón con el código: " + codigo);
        }
        cajon.setId(null);
        cajon.setCodigoCajon(codigo);
        if (cajon.getEstado() == null) {
            cajon.setEstado(CajonFermentacion.EstadoCajon.DISPONIBLE);
        }
        return cajonRepository.save(cajon);
    }

    @Transactional
    public CajonFermentacion actualizar(Long id, CajonFermentacion data) {
        CajonFermentacion cajon = obtenerPorId(id);
        String codigo = data.getCodigoCajon().trim();
        cajonRepository.findByCodigoCajon(codigo).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new BusinessException("Ya existe otro cajón con el código: " + codigo);
            }
        });
        cajon.setCodigoCajon(codigo);
        cajon.setCapacidadKg(data.getCapacidadKg());
        cajon.setTipoMadera(data.getTipoMadera());
        if (data.getEstado() != null) {
            cajon.setEstado(data.getEstado());
        }
        return cajonRepository.save(cajon);
    }

    @Transactional
    public CajonFermentacion actualizarEstado(Long id, CajonFermentacion.EstadoCajon nuevoEstado) {
        CajonFermentacion cajon = obtenerPorId(id);
        cajon.setEstado(nuevoEstado);
        return cajonRepository.save(cajon);
    }
}
