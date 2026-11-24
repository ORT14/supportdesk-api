package com.ort14.supportdesk.auth;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ort14.supportdesk.auth.AuthDtos.LoginRequest;
import com.ort14.supportdesk.auth.AuthDtos.TokenResponse;
import com.ort14.supportdesk.user.UserDtos.RegisterRequest;
import com.ort14.supportdesk.user.UserDtos.UserResponse;
import com.ort14.supportdesk.user.UserRepository;
import com.ort14.supportdesk.user.UserService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticación")
@SecurityRequirements
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final UserService userService;
    private final UserRepository users;
    private final TokenService tokenService;

    public AuthController(AuthenticationManager authenticationManager, UserService userService,
            UserRepository users, TokenService tokenService) {
        this.authenticationManager = authenticationManager;
        this.userService = userService;
        this.users = users;
        this.tokenService = tokenService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registro público de un cliente")
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return userService.register(request);
    }

    @PostMapping("/login")
    @Operation(summary = "Inicia sesión y devuelve un token JWT")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        String email = UserService.normalizeEmail(request.email());
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(email, request.password()));
        return users.findByEmail(authentication.getName())
                .map(tokenService::issue)
                .orElseThrow(() -> new BadCredentialsException("Usuario no encontrado"));
    }
}
