package pe.edu.upeu.yacsoncarrizales.notificacion.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.upeu.yacsoncarrizales.notificacion.entity.Notificacion;
import pe.edu.upeu.yacsoncarrizales.notificacion.messaging.NotificacionEvento;
import pe.edu.upeu.yacsoncarrizales.notificacion.messaging.NotificacionProductor;
import pe.edu.upeu.yacsoncarrizales.notificacion.repository.NotificacionRepository;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/notificaciones")
@RequiredArgsConstructor
public class NotificacionController {

    private final NotificacionProductor productor;
    private final NotificacionRepository repository;

    @PostMapping
    public ResponseEntity<Map<String, String>> solicitar(@Valid @RequestBody NotificacionEvento solicitud) {
        productor.publicar(solicitud.conTipo(NotificacionEvento.SOLICITADA));
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(Map.of(
                "referencia", solicitud.getReferencia(),
                "estado", "SOLICITADA"));
    }

    @GetMapping
    public List<Notificacion> listar() {
        return repository.findAll();
    }
}
