package com.eln.integration;

import com.eln.AbstractIntegrationTest;
import com.eln.model.Enums.Role;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AdminUtilisateurIntegrationTest extends AbstractIntegrationTest {

    @Test
    @DisplayName("GET /api/admin/utilisateurs retourne une page sans données sensibles aux ADMIN")
    void adminCanListUsersWithIdsWithoutSensitiveData() {
        String adminEmail = uniqueEmail("admin-list");
        String adminToken = registerAndLogin(adminEmail);
        promote(adminEmail, Role.ADMIN);

        String targetEmail = uniqueEmail("listed-user");
        registerUser(targetEmail, PASSWORD);
        var target = utilisateurRepository.findByEmail(targetEmail).orElseThrow();

        restTestClient.get()
                .uri("/api/admin/utilisateurs?page=0&size=100")
                .header("Authorization", "Bearer " + adminToken)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content[?(@.id == %d)].email".formatted(target.getId())).isEqualTo(targetEmail)
                .jsonPath("$.content[?(@.id == %d)].nom".formatted(target.getId())).isEqualTo("Testeur")
                .jsonPath("$.content[?(@.id == %d)].role".formatted(target.getId())).isEqualTo("TECHNICIEN")
                .jsonPath("$.content[?(@.id == %d)].motDePasseHash".formatted(target.getId())).doesNotExist()
                .jsonPath("$.page.totalElements").isNumber();
    }

    @Test
    @DisplayName("GET /api/admin/utilisateurs est réservé aux ADMIN")
    void nonAdminCannotListUsers() {
        String token = registerAndLogin(uniqueEmail("user-list-denied"));

        restTestClient.get()
                .uri("/api/admin/utilisateurs")
                .header("Authorization", "Bearer " + token)
                .exchange()
                .expectStatus().isForbidden();
    }
}
