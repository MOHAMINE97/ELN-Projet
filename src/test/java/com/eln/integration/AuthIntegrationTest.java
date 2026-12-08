package com.eln.integration;

import com.eln.AbstractIntegrationTest;
import com.eln.model.Enums.Role;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class AuthIntegrationTest extends AbstractIntegrationTest {

    @Test
    @DisplayName("POST /api/auth/register - crée un utilisateur TECHNICIEN et renvoie un token")
    void shouldRegisterNewUser() {
        String email = uniqueEmail("register");

        restTestClient.post()
                .uri("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .body(registerJson(email, PASSWORD))
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.email").isEqualTo(email)
                .jsonPath("$.role").isEqualTo("TECHNICIEN")
                .jsonPath("$.token").isNotEmpty()
                .jsonPath("$.expiresAt").isNotEmpty();
    }

    @Test
    @DisplayName("POST /api/auth/register - ignore un rôle ADMIN demandé par le client")
    void shouldForceTechnicienRoleOnRegister() {
        String email = uniqueEmail("escalade");

        restTestClient.post()
                .uri("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"email":"%s","motDePasse":"%s","nom":"Pirate","role":"ADMIN"}
                        """.formatted(email, PASSWORD))
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.role").isEqualTo("TECHNICIEN");
    }

    @Test
    @DisplayName("POST /api/auth/register - refuse un email déjà utilisé (409)")
    void shouldRejectDuplicateEmail() {
        String email = uniqueEmail("dup");
        registerUser(email, PASSWORD);

        restTestClient.post()
                .uri("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .body(registerJson(email, "OtherPass456!"))
                .exchange()
                .expectStatus().isEqualTo(409);
    }

    @Test
    @DisplayName("POST /api/auth/register - refuse un mot de passe trop court (400)")
    void shouldRejectShortPassword() {
        restTestClient.post()
                .uri("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .body(registerJson(uniqueEmail("short"), "abc"))
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    @DisplayName("POST /api/auth/login - retourne un JWT valide")
    void shouldLoginAndReturnJwt() {
        String email = uniqueEmail("login");
        registerUser(email, PASSWORD);

        restTestClient.post()
                .uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(loginJson(email, PASSWORD))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.token").isNotEmpty()
                .jsonPath("$.expiresAt").isNotEmpty();
    }

    @Test
    @DisplayName("GET /api/auth/me - restaure le profil et le rôle courant avec le JWT")
    void shouldReturnCurrentUserAndLatestRole() {
        String email = uniqueEmail("me");
        String token = registerAndLogin(email);
        long userId = utilisateurRepository.findByEmail(email).orElseThrow().getId();

        restTestClient.get()
                .uri("/api/auth/me")
                .header("Authorization", "Bearer " + token)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.userId").isEqualTo(userId)
                .jsonPath("$.email").isEqualTo(email)
                .jsonPath("$.nom").isEqualTo("Testeur")
                .jsonPath("$.role").isEqualTo("TECHNICIEN")
                .jsonPath("$.token").doesNotExist()
                .jsonPath("$.motDePasseHash").doesNotExist();

        promote(email, Role.CHERCHEUR);

        restTestClient.get()
                .uri("/api/auth/me")
                .header("Authorization", "Bearer " + token)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.role").isEqualTo("CHERCHEUR");
    }

    @Test
    @DisplayName("POST /api/auth/login - refuse un mauvais mot de passe (401)")
    void shouldRejectWrongPassword() {
        String email = uniqueEmail("wrongpwd");
        registerUser(email, PASSWORD);

        restTestClient.post()
                .uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(loginJson(email, "MauvaisMotDePasse"))
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    @DisplayName("POST /api/auth/login - refuse un utilisateur inconnu (401)")
    void shouldRejectUnknownUser() {
        restTestClient.post()
                .uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(loginJson(uniqueEmail("inconnu"), "Wrong1234"))
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    @DisplayName("GET /api/echantillons - 401 sans token")
    void shouldRejectUnauthenticated() {
        restTestClient.get()
                .uri("/api/echantillons")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    @DisplayName("GET /api/echantillons - 401 avec un token invalide")
    void shouldRejectGarbageToken() {
        restTestClient.get()
                .uri("/api/echantillons/mine")
                .header("Authorization", "Bearer pas.un.jwt")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    @DisplayName("GET /api/echantillons - 403 pour un TECHNICIEN, 200 pour un CHERCHEUR")
    void listAllIsRestrictedToPrivilegedRoles() {
        String email = uniqueEmail("liste");
        String token = registerAndLogin(email);

        restTestClient.get()
                .uri("/api/echantillons")
                .header("Authorization", "Bearer " + token)
                .exchange()
                .expectStatus().isForbidden();

        promote(email, Role.CHERCHEUR);

        restTestClient.get()
                .uri("/api/echantillons")
                .header("Authorization", "Bearer " + token)
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    @DisplayName("GET /api/echantillons/mine - accessible à un TECHNICIEN avec token")
    void technicienCanListOwnSamples() {
        String token = registerAndLogin(uniqueEmail("mine"));

        restTestClient.get()
                .uri("/api/echantillons/mine")
                .header("Authorization", "Bearer " + token)
                .exchange()
                .expectStatus().isOk();
    }






}
