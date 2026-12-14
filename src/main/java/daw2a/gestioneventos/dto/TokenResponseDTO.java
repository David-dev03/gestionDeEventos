package daw2a.gestioneventos.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class TokenResponseDTO {
    private final String token;
    private final String tokenType;
    private final long expiresIn;
    private final String username;
    private final String rol;
}
