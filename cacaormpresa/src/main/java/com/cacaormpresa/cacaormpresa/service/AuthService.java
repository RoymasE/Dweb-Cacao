package com.cacaormpresa.cacaormpresa.service;

import com.cacaormpresa.cacaormpresa.dto.AuthDto;
import com.cacaormpresa.cacaormpresa.entity.Rol;
import com.cacaormpresa.cacaormpresa.entity.Usuario;
import com.cacaormpresa.cacaormpresa.exception.BusinessException;
import com.cacaormpresa.cacaormpresa.repository.UsuarioRepository;
import com.cacaormpresa.cacaormpresa.security.JwtTokenProvider;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;

    public AuthService(AuthenticationManager authenticationManager,
                       UsuarioRepository usuarioRepository,
                       PasswordEncoder passwordEncoder,
                       JwtTokenProvider tokenProvider) {
        this.authenticationManager = authenticationManager;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
    }

    public AuthDto.AuthResponse login(AuthDto.LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername().trim(), request.getPassword())
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);
        String jwt = tokenProvider.generateToken(authentication);

        Usuario usuario = usuarioRepository.findByUsername(request.getUsername().trim())
                .orElseThrow(() -> new BusinessException("Usuario no encontrado tras autenticación"));

        return new AuthDto.AuthResponse(
                jwt,
                usuario.getUsername(),
                usuario.getRol().name(),
                usuario.getNombre() + " " + usuario.getApellido()
        );
    }

    @Transactional
    public Usuario register(AuthDto.RegisterRequest request) {
        Authentication currentAuth = SecurityContextHolder.getContext().getAuthentication();
        boolean isPrivilegedCaller = currentAuth != null
                && currentAuth.isAuthenticated()
                && currentAuth.getAuthorities().stream().anyMatch(a ->
                        "ROLE_ADMIN".equals(a.getAuthority()) || "ROLE_GERENTE".equals(a.getAuthority()));

        Rol targetRol = request.getRol() != null ? request.getRol() : Rol.VENDEDOR;
        if (!isPrivilegedCaller && targetRol != Rol.VENDEDOR) {
            throw new AccessDeniedException(
                    "Solo ADMIN o GERENTE pueden crear usuarios con rol " + targetRol.name()
                            + ". El autorregistro público solo permite el rol VENDEDOR.");
        }

        String normalizedUsername = request.getUsername().trim();
        String normalizedEmail = request.getEmail().trim().toLowerCase();

        if (usuarioRepository.existsByUsername(normalizedUsername)) {
            throw new BusinessException("El nombre de usuario '" + normalizedUsername + "' ya está registrado");
        }
        if (usuarioRepository.existsByEmail(normalizedEmail)) {
            throw new BusinessException("El correo '" + normalizedEmail + "' ya está en uso");
        }

        Usuario usuario = new Usuario(
                normalizedUsername,
                passwordEncoder.encode(request.getPassword()),
                request.getNombre().trim(),
                request.getApellido().trim(),
                normalizedEmail,
                targetRol
        );

        return usuarioRepository.save(usuario);
    }
}
