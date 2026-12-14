package daw2a.gestioneventos.dto;

import daw2a.gestioneventos.dominio.Rol;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class UsuarioResponseDTO {
    private final Long id;
    private final String username;
    private final String email;
    private final Rol rol;
}
