package pe.edu.upeu.yacsoncarrizales.notificacion.messaging;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class NotificacionProductor {

    private final KafkaTemplate<String, NotificacionEvento> kafkaTemplate;
    private final String topic;

    public NotificacionProductor(KafkaTemplate<String, NotificacionEvento> kafkaTemplate,
                                 @Value("${app.kafka.topic.eventos}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    public void publicar(NotificacionEvento evento) {
        kafkaTemplate.send(topic, evento.getReferencia(), evento);
        log.info("Publicado {} referencia={} en {}", evento.getTipo(), evento.getReferencia(), topic);
    }
}
