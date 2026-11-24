package com.ort14.supportdesk.user;

import java.util.List;
import java.util.Locale;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ort14.supportdesk.common.BusinessRuleException;
import com.ort14.supportdesk.common.ResourceNotFoundException;
import com.ort14.supportdesk.user.UserDtos.CreateUserRequest;
import com.ort14.supportdesk.user.UserDtos.RegisterRequest;
import com.ort14.supportdesk.user.UserDtos.UserResponse;

@Service
public class UserService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    /** Alta pública: siempre crea un usuario con rol CUSTOMER. */
    @Transactional
    public UserResponse register(RegisterRequest request) {
        return create(request.email(), request.fullName(), request.password(), Role.CUSTOMER);
    }

    /** Alta por un administrador, con cualquier rol. */
    @Transactional
    public UserResponse createByAdmin(CreateUserRequest request) {
        return create(request.email(), request.fullName(), request.password(), request.role());
    }

    @Transactional(readOnly = true)
    public List<UserResponse> list(Role role) {
        List<User> result = role == null
                ? users.findAllByOrderByFullNameAsc()
                : users.findByRoleOrderByFullNameAsc(role);
        return result.stream().map(UserResponse::from).toList();
    }

    @Transactional
    public UserResponse updateStatus(Long id, boolean active, User actor) {
        User user = users.findById(id).orElseThrow(() -> new ResourceNotFoundException("Usuario", id));
        if (user.getId().equals(actor.getId()) && !active) {
            throw new BusinessRuleException("No puedes desactivar tu propio usuario");
        }
        user.setActive(active);
        return UserResponse.from(user);
    }

    public static String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    private UserResponse create(String email, String fullName, String rawPassword, Role role) {
        String normalizedEmail = normalizeEmail(email);
        if (users.existsByEmail(normalizedEmail)) {
            throw new BusinessRuleException("Ya existe un usuario con el email " + normalizedEmail);
        }
        User user = new User(normalizedEmail, fullName.trim(), passwordEncoder.encode(rawPassword), role);
        try {
            return UserResponse.from(users.saveAndFlush(user));
        } catch (DataIntegrityViolationException ex) {
            // Dos altas simultáneas con el mismo email: la restricción única de la BD decide.
            throw new BusinessRuleException("Ya existe un usuario con el email " + normalizedEmail);
        }
    }
}
