package com.eln.integration;

import com.eln.AbstractIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.http.MediaType;


class AuthIntegrationTest extends AbstractIntegrationTest {


    @Test
    @DisplayName("POST /api/auth/register - crée un nouvel utilisateur")
    void shouldRegisterNewUser() {
        restTestClient.post()
                .uri("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                    {"email":"test@eln.com","password":"SecurePass123!"}
                    """)
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.email").isEqualTo("test@eln.com");
    }

    @Test
    @DisplayName("GET /api/echantillons - retourne la liste avec token")
    void shouldReturnEchantillonsWithToken() {
        registerUser("user@eln.com", "SecurePass123!");
        String token = authenticate("user@eln.com", "SecurePass123!");

        restTestClient.get()
                .uri("/api/echantillons")
                .header("Authorization", "Bearer " + token)
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    @DisplayName("POST /api/auth/register - refuse un email déjà utilisé")
    void shouldRejectDuplicateEmail() {
        // 1er enregistrement
        registerUser("dup@eln.com", "SecurePass123!");

        // 2e tentative → doit échouer
        restTestClient.post()
                .uri("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                {"email":"dup@eln.com","password":"OtherPass456!"}
                """)
                .exchange()
                .expectStatus().isEqualTo(409); // ou 400 selon votre API
    }

    @Test
    @DisplayName("POST /api/auth/login - retourne un JWT valide")
    void shouldLoginAndReturnJwt() {
        registerUser("login@eln.com", "SecurePass123!");

        restTestClient.post()
                .uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                {"email":"login@eln.com","password":"SecurePass123!"}
                """)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.token").isNotEmpty();
    }

    @Test
    @DisplayName("POST /api/auth/login - refuse des identifiants invalides")
    void shouldRejectInvalidCredentials() {
        restTestClient.post()
                .uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                {"email":"unknown@eln.com","password":"Wrong"}
                """)
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    @DisplayName("GET /api/echantillons - retourne 401 sans token")
    void shouldRejectUnauthenticated() {
        restTestClient.get()
                .uri("/api/echantillons")
                .exchange()
                .expectStatus().isUnauthorized();
    }

}