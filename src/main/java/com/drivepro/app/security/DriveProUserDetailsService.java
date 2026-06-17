package com.drivepro.app.security;

import com.drivepro.app.entity.Usuario;
import com.drivepro.app.repository.UsuarioRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Carga el Usuario desde la base de datos usando el correo como identificador.
 *
 * Es invocado por JwtAuthFilter después de validar el token JWT de Supabase.
 * De esta forma, el rol real del usuario siempre viene de nuestra BD,
 * no del token (más seguro y consistente con la tabla usuarios).
 */
@Service
public class DriveProUserDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    public DriveProUserDetailsService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String correo) throws UsernameNotFoundException {
        Usuario usuario = usuarioRepository.findByCorreo(correo)
                .orElseThrow(() ->
                    new UsernameNotFoundException("Usuario no encontrado con correo: " + correo)
                );
        return new DriveProUserDetails(usuario);
    }
}
