package daw2a.gestioneventos.web;

import daw2a.gestioneventos.dominio.Participante;
import daw2a.gestioneventos.dto.ParticipanteRequestDTO;
import daw2a.gestioneventos.dto.ParticipanteResponseDTO;
import daw2a.gestioneventos.servicio.ParticipanteServicio;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/participantes")
public class ParticipanteControlador {

    private final ParticipanteServicio participanteServicio;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public ParticipanteControlador(ParticipanteServicio participanteServicio) {
        this.participanteServicio = participanteServicio;
    }

    @GetMapping
    public ResponseEntity<List<ParticipanteResponseDTO>> listar() {
        List<ParticipanteResponseDTO> participantes = participanteServicio.listarParticipantes().stream()
                .map(this::toDTO)
                .toList();
        return ResponseEntity.ok(participantes);
    }

    @PostMapping
    public ResponseEntity<ParticipanteResponseDTO> crear(@Valid @RequestBody ParticipanteRequestDTO dto) {
        Participante entidad = Participante.builder()
                .nombre(dto.getNombre())
                .usuario(dto.getUsuario())
                .contrasenia(dto.getContrasenia() != null ? encoder.encode(dto.getContrasenia()) : "")
                .build();
        Participante creado = participanteServicio.crearParticipante(entidad);
        return ResponseEntity.status(HttpStatus.CREATED).body(toDTO(creado));
    }

    private ParticipanteResponseDTO toDTO(Participante p) {
        return new ParticipanteResponseDTO(
                p.getId(),
                p.getNombre(),
                p.getUsuario(),
                p.getEvento() != null ? p.getEvento().getId() : null
        );
    }
}
