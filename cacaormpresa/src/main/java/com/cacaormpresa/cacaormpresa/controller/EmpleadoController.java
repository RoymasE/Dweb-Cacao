package com.cacaormpresa.cacaormpresa.controller;

import com.cacaormpresa.cacaormpresa.entity.Empleado;
import com.cacaormpresa.cacaormpresa.repository.EmpleadoRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/empleados")
@Tag(name = "Empleados (RF-03)")
@PreAuthorize("hasAnyRole('ADMIN', 'GERENTE')")
public class EmpleadoController {
    private final EmpleadoRepository repository;
    public EmpleadoController(EmpleadoRepository repository) { this.repository = repository; }
    @GetMapping public List<Empleado> listar() { return repository.findAll(); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public Empleado crear(@Valid @RequestBody Empleado empleado) { empleado.setId(null); return repository.save(empleado); }
    @PutMapping("/{id}")
    public Empleado actualizar(@PathVariable Long id, @Valid @RequestBody Empleado empleado) {
        Empleado actual = repository.findById(id).orElseThrow(() -> new IllegalArgumentException("Empleado no encontrado"));
        actual.setNombres(empleado.getNombres()); actual.setApellidos(empleado.getApellidos());
        actual.setDocumento(empleado.getDocumento()); actual.setCargo(empleado.getCargo());
        actual.setEmail(empleado.getEmail()); actual.setTelefono(empleado.getTelefono());
        actual.setFechaIngreso(empleado.getFechaIngreso()); actual.setActivo(empleado.getActivo());
        return repository.save(actual);
    }
    @PatchMapping("/{id}/estado")
    public Empleado cambiarEstado(@PathVariable Long id, @RequestParam boolean activo) {
        Empleado actual = repository.findById(id).orElseThrow(() -> new IllegalArgumentException("Empleado no encontrado"));
        actual.setActivo(activo); return repository.save(actual);
    }
}
