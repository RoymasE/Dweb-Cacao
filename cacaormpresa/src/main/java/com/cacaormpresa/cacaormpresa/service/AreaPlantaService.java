package com.cacaormpresa.cacaormpresa.service;

import com.cacaormpresa.cacaormpresa.entity.AreaPlanta;
import com.cacaormpresa.cacaormpresa.exception.BusinessException;
import com.cacaormpresa.cacaormpresa.exception.ResourceNotFoundException;
import com.cacaormpresa.cacaormpresa.repository.AreaPlantaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AreaPlantaService {

    private final AreaPlantaRepository areaPlantaRepository;

    public AreaPlantaService(AreaPlantaRepository areaPlantaRepository) {
        this.areaPlantaRepository = areaPlantaRepository;
    }

    public List<AreaPlanta> listarTodas() {
        return areaPlantaRepository.findAll();
    }

    public AreaPlanta obtenerPorId(Long id) {
        return areaPlantaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Área de planta no encontrada con ID: " + id));
    }

    @Transactional
    public AreaPlanta guardar(AreaPlanta areaPlanta) {
        String nombre = areaPlanta.getNombre().trim();
        if (areaPlantaRepository.findByNombre(nombre).isPresent()) {
            throw new BusinessException("Ya existe un área de planta registrada con el nombre: " + nombre);
        }
        areaPlanta.setNombre(nombre);
        return areaPlantaRepository.save(areaPlanta);
    }

    @Transactional
    public AreaPlanta actualizar(Long id, AreaPlanta data) {
        AreaPlanta area = obtenerPorId(id);
        String nombre = data.getNombre().trim();
        areaPlantaRepository.findByNombre(nombre).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new BusinessException("Ya existe otra área de planta con el nombre: " + nombre);
            }
        });
        area.setNombre(nombre);
        area.setDescripcion(data.getDescripcion());
        area.setResponsable(data.getResponsable());
        return areaPlantaRepository.save(area);
    }
}
