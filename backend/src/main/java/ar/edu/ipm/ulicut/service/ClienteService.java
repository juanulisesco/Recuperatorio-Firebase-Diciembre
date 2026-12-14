package ar.edu.ipm.ulicut.service;

import ar.edu.ipm.ulicut.dto.RegistroSolicitud;
import ar.edu.ipm.ulicut.dto.UsuarioRespuesta;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClienteService {

    private final CreadorUsuario creadorUsuario;
    private final Mapeador mapeador;

    public ClienteService(CreadorUsuario creadorUsuario, Mapeador mapeador) {
        this.creadorUsuario = creadorUsuario;
        this.mapeador = mapeador;
    }

    /** Registro público: siempre crea un cliente (sin rol de peluquero ni de administrador). */
    @Transactional
    public UsuarioRespuesta registrar(RegistroSolicitud solicitud) {
        return mapeador.usuario(creadorUsuario.crear(solicitud.nombre(), solicitud.apellido(),
                solicitud.email(), solicitud.contrasenia(), false, false));
    }
}
