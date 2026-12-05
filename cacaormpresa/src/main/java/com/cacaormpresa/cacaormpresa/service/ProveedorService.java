package com.cacaormpresa.cacaormpresa.service;

import com.cacaormpresa.cacaormpresa.entity.Proveedor;
import com.cacaormpresa.cacaormpresa.exception.BusinessException;
import com.cacaormpresa.cacaormpresa.exception.ResourceNotFoundException;
import com.cacaormpresa.cacaormpresa.repository.ProveedorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProveedorService {

    private final ProveedorRepository proveedorRepository;

    public ProveedorService(ProveedorRepository proveedorRepository) {
        this.proveedorRepository = proveedorRepository;
    }

    public List<Proveedor> listarTodos() {
        return proveedorRepository.findAll();
    }

    public List<Proveedor> listarActivos() {
        return proveedorRepository.findByActivoTrue();
    }

    public Proveedor obtenerPorId(Long id) {
        return proveedorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Proveedor no encontrado con ID: " + id));
    }

    @Transactional
    public Proveedor crear(Proveedor proveedor) {
        String dniRuc = proveedor.getDniRuc().trim();
        if (proveedorRepository.findByDniRuc(dniRuc).isPresent()) {
            throw new BusinessException("Ya existe un proveedor registrado con el DNI/RUC: " + dniRuc);
        }
        proveedor.setId(null);
        proveedor.setDniRuc(dniRuc);
        proveedor.setNombreCompleto(proveedor.getNombreCompleto().trim());
        proveedor.setComunidadSector(proveedor.getComunidadSector().trim());
        return proveedorRepository.save(proveedor);
    }

    @Transactional
    public Proveedor actualizar(Long id, Proveedor data) {
        Proveedor prov = obtenerPorId(id);
        String dniRuc = data.getDniRuc().trim();
        proveedorRepository.findByDniRuc(dniRuc).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new BusinessException("Ya existe otro proveedor registrado con el DNI/RUC: " + dniRuc);
            }
        });
        prov.setNombreCompleto(data.getNombreCompleto().trim());
        prov.setDniRuc(dniRuc);
        prov.setComunidadSector(data.getComunidadSector().trim());
        prov.setParcelaOrigen(data.getParcelaOrigen());
        prov.setCodigoContratoComunal(data.getCodigoContratoComunal());
        prov.setTelefono(data.getTelefono());
        prov.setHectareas(data.getHectareas());
        if (data.getActivo() != null) {
            prov.setActivo(data.getActivo());
        }
        return proveedorRepository.save(prov);
    }

    @Transactional
    public void cambiarEstado(Long id, boolean activo) {
        Proveedor prov = obtenerPorId(id);
        prov.setActivo(activo);
        proveedorRepository.save(prov);
    }
}
