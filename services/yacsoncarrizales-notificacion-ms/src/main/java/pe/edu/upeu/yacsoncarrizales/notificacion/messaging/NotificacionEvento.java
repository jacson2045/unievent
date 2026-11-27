package pe.edu.upeu.yacsoncarrizales.notificacion.messaging;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NotificacionEvento {

    public static final String SOLICITADA = "notificacion.solicitada";
    public static final String ENVIADA = "notificacion.enviada";
    public static final String FALLIDA = "notificacion.fallida";

    private String tipo;

    @NotBlank
    @Size(max = 40)
    private String referencia;

    @NotBlank
    @Size(max = 120)
    private String destinatario;

    @NotBlank
    @Size(max = 20)
    private String canal;

    @NotBlank
    @Size(max = 255)
    private String mensaje;

    public NotificacionEvento conTipo(String nuevoTipo) {
        return new NotificacionEvento(nuevoTipo, referencia, destinatario, canal, mensaje);
    }
}
