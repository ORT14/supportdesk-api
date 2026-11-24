package com.ort14.supportdesk.auth;

import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.ort14.supportdesk.user.User;
import com.ort14.supportdesk.user.UserRepository;

/**
 * Obtiene el usuario autenticado a partir del "sub" del JWT. Si el usuario ya no existe
 * o ha sido desactivado después de emitir el token, la petición se rechaza con 401.
 */
@Component
public class CurrentUserProvider {

    private final UserRepository users;

    public CurrentUserProvider(UserRepository users) {
        this.users = users;
    }

    @Transactional(readOnly = true)
    public User get() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken jwtAuthentication)) {
            throw new InsufficientAuthenticationException("Se requiere un token JWT");
        }
        long userId;
        try {
            userId = Long.parseLong(jwtAuthentication.getToken().getSubject());
        } catch (NumberFormatException ex) {
            throw new InsufficientAuthenticationException("Token no válido");
        }
        User user = users.findById(userId)
                .orElseThrow(() -> new InsufficientAuthenticationException("El usuario del token ya no existe"));
        if (!user.isActive()) {
            throw new DisabledException("Usuario desactivado");
        }
        return user;
    }
}
