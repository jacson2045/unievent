package pe.edu.upeu.yacsoncarrizales.notificacion.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.upeu.yacsoncarrizales.notificacion.entity.Notificacion;
import pe.edu.upeu.yacsoncarrizales.notificacion.repository.NotificacionRepository;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificacionConsumidor {

    private static final String DESTINATARIO_INVALIDO = "INVALIDO";

    private final NotificacionRepository repository;
    private final NotificacionProductor productor;

    @KafkaListener(topics = "${app.kafka.topic.eventos}", groupId = "${spring.kafka.consumer.group-id}")
    @Transactional
    public void consumir(NotificacionEvento evento) {

        if (!NotificacionEvento.SOLICITADA.equals(evento.getTipo())) {
            return;
        }

        if (repository.existsByReferencia(evento.getReferencia())) {
            log.warn("Referencia {} ya registrada: mensaje repetido ignorado", evento.getReferencia());
            return;
        }

        Notificacion notificacion = new Notificacion();
        notificacion.setReferencia(evento.getReferencia());
        notificacion.setDestinatario(evento.getDestinatario());
        notificacion.setCanal(evento.getCanal());
        notificacion.setMensaje(evento.getMensaje());
        notificacion.setEstado("PENDIENTE");
        repository.saveAndFlush(notificacion);
        log.info("Referencia {} registrada en PENDIENTE", evento.getReferencia());

        if (DESTINATARIO_INVALIDO.equals(evento.getDestinatario())) {
            notificacion.setEstado("CANCELADA");
            repository.save(notificacion);
            productor.publicar(evento.conTipo(NotificacionEvento.FALLIDA));
            log.warn("Compensación: referencia {} CANCELADA", evento.getReferencia());
            return;
        }

        notificacion.setEstado("ENVIADA");
        repository.save(notificacion);
        productor.publicar(evento.conTipo(NotificacionEvento.ENVIADA));
        log.info("Referencia {} ENVIADA", evento.getReferencia());
    }
}
