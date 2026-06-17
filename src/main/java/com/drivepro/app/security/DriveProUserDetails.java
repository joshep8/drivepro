package com.drivepro.app.security;

import com.drivepro.app.entity.Usuario;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Adapta la entidad Usuario al contrato UserDetails de Spring Security.
 *
 * Spring Security usará este objeto para:
 *  - Verificar si la cuenta está activa
 *  - Proveer los roles para @PreAuthorize y sec:authorize en Thymeleaf
 *  - Exponer el usuario autenticado via SecurityContextHolder
 */
public class DriveProUserDetails implements UserDetails {

    private final Usuario usuario;

    public DriveProUserDetails(Usuario usuario) {
        this.usuario = usuario;
    }

    /** Devuelve el rol como ROLE_ADMINISTRADOR / ROLE_INSTRUCTOR / ROLE_ALUMNO */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        String roleName = "ROLE_" + usuario.getRol().getNombreRol().toUpperCase();
        return List.of(new SimpleGrantedAuthority(roleName));
    }

    /** No usamos password propia — la auth la maneja Supabase */
    @Override
    public String getPassword() { return null; }

    /** Usamos el correo como username */
    @Override
    public String getUsername() { return usuario.getCorreo(); }

    @Override
    public boolean isAccountNonExpired()    { return true; }

    @Override
    public boolean isAccountNonLocked()     { return usuario.getActivo(); }

    @Override
    public boolean isCredentialsNonExpired(){ return true; }

    @Override
    public boolean isEnabled()              { return usuario.getActivo(); }

    /** Acceso directo a la entidad para usarla en controllers y vistas */
    public Usuario getUsuario() { return usuario; }

    public UUID getId()         { return usuario.getIdUsuario(); }

    public String getNombreCompleto() { return usuario.getNombreCompleto(); }

    public boolean isAdmin() {
        return usuario.getRol().getIdRol() == 1;
    }

    public boolean isInstructor() {
        return usuario.getRol().getIdRol() == 2;
    }

    public boolean isAlumno() {
        return usuario.getRol().getIdRol() == 3;
    }
}
