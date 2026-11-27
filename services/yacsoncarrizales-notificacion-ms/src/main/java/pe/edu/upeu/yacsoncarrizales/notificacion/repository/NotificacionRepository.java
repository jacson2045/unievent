package pe.edu.upeu.yacsoncarrizales.notificacion.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.upeu.yacsoncarrizales.notificacion.entity.Notificacion;

public interface NotificacionRepository extends JpaRepository<Notificacion, Long> {

    boolean existsByReferencia(String referencia);
}
