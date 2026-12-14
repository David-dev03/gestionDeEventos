package daw2a.gestioneventos.web;

import daw2a.gestioneventos.dto.LoginRequestDTO;
import daw2a.gestioneventos.dto.RegisterRequestDTO;
import daw2a.gestioneventos.dto.TokenResponseDTO;
import daw2a.gestioneventos.dto.UsuarioResponseDTO;
import daw2a.gestioneventos.servicio.AuthServicio;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthControlador {

    private final AuthServicio authServicio;

    public AuthControlador(AuthServicio authServicio) {
        this.authServicio = authServicio;
    }

    @PostMapping("/register")
    public ResponseEntity<UsuarioResponseDTO> register(@Valid @RequestBody RegisterRequestDTO request) {
        UsuarioResponseDTO creado = authServicio.registrar(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @PostMapping("/login")
    public ResponseEntity<TokenResponseDTO> login(@Valid @RequestBody LoginRequestDTO request) {
        TokenResponseDTO token = authServicio.login(request);
        return ResponseEntity.ok(token);
    }

    @GetMapping("/me")
    public ResponseEntity<UsuarioResponseDTO> me(Authentication authentication) {
        UsuarioResponseDTO usuario = authServicio.obtenerPerfilActual(authentication.getName());
        return ResponseEntity.ok(usuario);
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorizationHeader) {
        authServicio.logout(authorizationHeader);
        return ResponseEntity.ok(Map.of("message", "Sesión cerrada correctamente"));
    }
}
