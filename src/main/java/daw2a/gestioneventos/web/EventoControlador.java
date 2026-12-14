package daw2a.gestioneventos.web;

import daw2a.gestioneventos.dto.EventoRequestDTO;
import daw2a.gestioneventos.dto.EventoResponseDTO;
import daw2a.gestioneventos.servicio.EventoServicio;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/eventos")
public class EventoControlador {

    private final EventoServicio eventoServicio;

    public EventoControlador(EventoServicio eventoServicio) {
        this.eventoServicio = eventoServicio;
    }

    @GetMapping
    public ResponseEntity<Page<EventoResponseDTO>> getEventos(Pageable pageable) {
        Page<EventoResponseDTO> eventos = eventoServicio.listarEventos(pageable);
        return ResponseEntity.ok(eventos);
    }

    @GetMapping("/id/{id}")
    public ResponseEntity<EventoResponseDTO> obtenEventoPorId(@PathVariable Long id) {
        EventoResponseDTO evento = eventoServicio.obtenEventoPorId(id);
        return ResponseEntity.ok(evento);
    }

    @GetMapping("/nombre/{nombre}")
    public ResponseEntity<EventoResponseDTO> obtenEventoPorNombre(@PathVariable String nombre) {
        EventoResponseDTO evento = eventoServicio.obtenEventoPorNombre(nombre);
        return ResponseEntity.ok(evento);
    }

    @PostMapping
    public ResponseEntity<EventoResponseDTO> creaEvento(@Valid @RequestBody EventoRequestDTO evento) {
        EventoResponseDTO eventoGuardado = eventoServicio.crearEvento(evento);
        return ResponseEntity.status(HttpStatus.CREATED).body(eventoGuardado);
    }

    @PutMapping("agregar-participante/{idEvento}/{idParticipante}")
    public ResponseEntity<EventoResponseDTO> agregarParticipante(
            @PathVariable Long idEvento,
            @PathVariable Long idParticipante) {
        EventoResponseDTO eventoActualizado = eventoServicio.agregarParticipante(idEvento, idParticipante);
        return ResponseEntity.ok(eventoActualizado);
    }

    @PutMapping("/{id}")
    public ResponseEntity<EventoResponseDTO> editEvento(
            @PathVariable Long id,
            @Valid @RequestBody EventoRequestDTO evento) {
        EventoResponseDTO eventoActualizado = eventoServicio.actualizarEvento(id, evento);
        return ResponseEntity.ok(eventoActualizado);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarEvento(@PathVariable Long id) {
        eventoServicio.eliminarEvento(id);
        return ResponseEntity.noContent().build();
    }
}
