package com.drivepro.app.repository;

import com.drivepro.app.entity.Notificacion;
import com.drivepro.app.enums.NotifEstado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface NotificacionRepository extends JpaRepository<Notificacion, UUID> {

    List<Notificacion> findByUsuarioIdUsuarioOrderByFechaEnvioDesc(UUID idUsuario);

    long countByUsuarioIdUsuarioAndEstadoNotificacion(UUID idUsuario, NotifEstado estado);
}
