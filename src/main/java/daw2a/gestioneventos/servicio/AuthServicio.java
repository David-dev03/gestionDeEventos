package daw2a.gestioneventos.servicio;

import daw2a.gestioneventos.dominio.Rol;
import daw2a.gestioneventos.dominio.Usuario;
import daw2a.gestioneventos.dto.LoginRequestDTO;
import daw2a.gestioneventos.dto.RegisterRequestDTO;
import daw2a.gestioneventos.dto.TokenResponseDTO;
import daw2a.gestioneventos.dto.UsuarioResponseDTO;
import daw2a.gestioneventos.exception.UsuarioDuplicadoException;
import daw2a.gestioneventos.repo.UsuarioRepo;
import daw2a.gestioneventos.security.JwtService;
import daw2a.gestioneventos.security.TokenBlacklistService;
import io.jsonwebtoken.Claims;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthServicio {

    private final UsuarioRepo usuarioRepo;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final TokenBlacklistService tokenBlacklistService;

    public AuthServicio(
            UsuarioRepo usuarioRepo,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            TokenBlacklistService tokenBlacklistService) {
        this.usuarioRepo = usuarioRepo;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.tokenBlacklistService = tokenBlacklistService;
    }

    public UsuarioResponseDTO registrar(RegisterRequestDTO dto) {
        if (usuarioRepo.existsByUsername(dto.getUsername())) {
            throw new UsuarioDuplicadoException("username");
        }
        if (usuarioRepo.existsByEmail(dto.getEmail())) {
            throw new UsuarioDuplicadoException("email");
        }

        Rol rolAsignado = dto.getRol() != null ? dto.getRol() : Rol.PARTICIPANTE;
        Usuario usuario = Usuario.builder()
                .username(dto.getUsername())
                .email(dto.getEmail())
                .password(passwordEncoder.encode(dto.getPassword()))
                .rol(rolAsignado)
                .build();

        Usuario guardado = usuarioRepo.save(usuario);
        return toDTO(guardado);
    }

    public TokenResponseDTO login(LoginRequestDTO dto) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(dto.getUsername(), dto.getPassword())
        );

        Usuario usuario = usuarioRepo.findByUsername(dto.getUsername())
                .orElseThrow(() -> new BadCredentialsException("Credenciales inválidas"));

        String token = jwtService.generateToken(usuario);
        return new TokenResponseDTO(
                token,
                "Bearer",
                jwtService.getExpirationSeconds(),
                usuario.getUsername(),
                usuario.getRol().name()
        );
    }

    public UsuarioResponseDTO obtenerPerfilActual(String username) {
        Usuario usuario = usuarioRepo.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
        return toDTO(usuario);
    }

    public void logout(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            throw new BadCredentialsException("Falta el token Bearer para cerrar sesión");
        }
        String token = authorizationHeader.substring(7).trim();
        Claims claims = jwtService.parseClaims(token);
        tokenBlacklistService.revoke(claims.getId(), claims.getExpiration().toInstant());
    }

    private UsuarioResponseDTO toDTO(Usuario usuario) {
        return new UsuarioResponseDTO(
                usuario.getId(),
                usuario.getUsername(),
                usuario.getEmail(),
                usuario.getRol()
        );
    }
}
