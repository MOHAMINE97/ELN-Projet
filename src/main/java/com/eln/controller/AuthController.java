package com.eln.controller;

import com.eln.dto.AuthDTO;
import com.eln.security.UserPrincipal;
import com.eln.service.AuthService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@SecurityRequirements
@RequestMapping("/api/auth")
@Tag(name = "Authentification", description = "Connexion et inscription")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthDTO.AuthResponse> inscrire(@Valid @RequestBody AuthDTO.RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.inscrire(request));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthDTO.AuthResponse> connecter(@Valid @RequestBody AuthDTO.LoginRequest request) {
        return ResponseEntity.ok(authService.connecter(request));
    }

    @GetMapping("/me")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<AuthDTO.UserResponse> utilisateurCourant(
            @AuthenticationPrincipal UserPrincipal utilisateur) {
        return ResponseEntity.ok(new AuthDTO.UserResponse(
                utilisateur.getId(), utilisateur.getEmail(), utilisateur.getNom(), utilisateur.getRole()));
    }
}
