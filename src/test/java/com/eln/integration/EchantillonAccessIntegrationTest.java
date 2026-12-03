package com.eln.integration;

import com.eln.AbstractIntegrationTest;
import com.eln.model.Enums.Role;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.UUID;

class EchantillonAccessIntegrationTest extends AbstractIntegrationTest {

    private static String ref() {
        return "REF-" + UUID.randomUUID().toString().substring(0, 8);
    }

    @Test
    @DisplayName("POST /api/echantillons - crée un échantillon (201 + Location)")
    void shouldCreateSample() {
        String token = registerAndLogin(uniqueEmail("creer"));
        String reference = ref();

        restTestClient.post()
                .uri("/api/echantillons")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"reference":"%s","materiau":"SiC","description":"Test"}
                        """.formatted(reference))
                .exchange()
                .expectStatus().isCreated()
                .expectHeader().exists("Location")
                .expectBody()
                .jsonPath("$.reference").isEqualTo(reference);
    }

    @Test
    @DisplayName("POST /api/echantillons - refuse une référence en double (409)")
    void shouldRejectDuplicateReference() {
        String token = registerAndLogin(uniqueEmail("doublon"));
        String reference = ref();
        createEchantillon(token, reference);

        restTestClient.post()
                .uri("/api/echantillons")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"reference":"%s","materiau":"SiC"}
                        """.formatted(reference))
                .exchange()
                .expectStatus().isEqualTo(409);
    }

    @Test
    @DisplayName("POST /api/echantillons - 400 si le matériau est manquant")
    void shouldRejectInvalidPayload() {
        String token = registerAndLogin(uniqueEmail("invalide"));

        restTestClient.post()
                .uri("/api/echantillons")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"reference":"%s"}
                        """.formatted(ref()))
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    @DisplayName("POST /api/echantillons - 400 (et non 500) si le JSON est mal formé")
    void shouldReturn400OnMalformedJson() {
        String token = registerAndLogin(uniqueEmail("json"));

        restTestClient.post()
                .uri("/api/echantillons")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{ceci n'est pas du json")
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    @DisplayName("GET /api/echantillons/{id} - un TECHNICIEN ne voit pas l'échantillon d'un autre (403)")
    void technicienCannotReadOthersSample() {
        String ownerToken = registerAndLogin(uniqueEmail("proprio"));
        String otherToken = registerAndLogin(uniqueEmail("autre"));
        long id = createEchantillon(ownerToken, ref());

        restTestClient.get()
                .uri("/api/echantillons/" + id)
                .header("Authorization", "Bearer " + otherToken)
                .exchange()
                .expectStatus().isForbidden();

        restTestClient.get()
                .uri("/api/echantillons/" + id)
                .header("Authorization", "Bearer " + ownerToken)
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    @DisplayName("GET /api/echantillons/{id} - un CHERCHEUR voit l'échantillon d'un autre")
    void chercheurCanReadAnySample() {
        String ownerToken = registerAndLogin(uniqueEmail("proprio2"));
        String chercheurEmail = uniqueEmail("chercheur");
        String chercheurToken = registerAndLogin(chercheurEmail);
        promote(chercheurEmail, Role.CHERCHEUR);
        long id = createEchantillon(ownerToken, ref());

        restTestClient.get()
                .uri("/api/echantillons/" + id)
                .header("Authorization", "Bearer " + chercheurToken)
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    @DisplayName("GET /api/echantillons/{id} - 404 si l'échantillon n'existe pas")
    void shouldReturn404ForUnknownSample() {
        String token = registerAndLogin(uniqueEmail("inconnu"));

        restTestClient.get()
                .uri("/api/echantillons/999999999")
                .header("Authorization", "Bearer " + token)
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    @DisplayName("POST /{id}/etapes et /{id}/resultats - ajout puis lecture dans le détail")
    void shouldAddStepAndResult() {
        String token = registerAndLogin(uniqueEmail("etapes"));
        long id = createEchantillon(token, ref());

        restTestClient.post()
                .uri("/api/echantillons/" + id + "/etapes")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"type":"GRAVURE_PLASMA","dateExecution":"2026-09-19T10:00:00",
                         "pressionMbar":0.05,"puissancePlasmaWatts":150,"dureeMinutes":12}
                        """)
                .exchange()
                .expectStatus().isCreated();

        restTestClient.post()
                .uri("/api/echantillons/" + id + "/resultats")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"type":"EPAISSEUR","dateMesure":"2026-09-19T14:00:00","valeur":250.5,"unite":"nm"}
                        """)
                .exchange()
                .expectStatus().isCreated();

        restTestClient.get()
                .uri("/api/echantillons/" + id)
                .header("Authorization", "Bearer " + token)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.etapes.length()").isEqualTo(1)
                .jsonPath("$.resultats.length()").isEqualTo(1);
    }

    @Test
    @DisplayName("POST /{id}/etapes - un TECHNICIEN ne peut pas modifier l'échantillon d'un autre (403)")
    void technicienCannotAddStepToOthersSample() {
        String ownerToken = registerAndLogin(uniqueEmail("proprio3"));
        String otherToken = registerAndLogin(uniqueEmail("intrus"));
        long id = createEchantillon(ownerToken, ref());

        restTestClient.post()
                .uri("/api/echantillons/" + id + "/etapes")
                .header("Authorization", "Bearer " + otherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"type":"GRAVURE_PLASMA","dateExecution":"2026-09-19T10:00:00"}
                        """)
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    @DisplayName("DELETE /api/echantillons/{id} - réservé aux ADMIN")
    void onlyAdminCanDelete() {
        String ownerEmail = uniqueEmail("suppr");
        String ownerToken = registerAndLogin(ownerEmail);
        long id = createEchantillon(ownerToken, ref());

        // Le propriétaire (TECHNICIEN) ne peut pas supprimer son propre échantillon
        restTestClient.delete()
                .uri("/api/echantillons/" + id)
                .header("Authorization", "Bearer " + ownerToken)
                .exchange()
                .expectStatus().isForbidden();

        // Un CHERCHEUR non plus
        promote(ownerEmail, Role.CHERCHEUR);
        restTestClient.delete()
                .uri("/api/echantillons/" + id)
                .header("Authorization", "Bearer " + ownerToken)
                .exchange()
                .expectStatus().isForbidden();

        // Un ADMIN oui
        promote(ownerEmail, Role.ADMIN);
        restTestClient.delete()
                .uri("/api/echantillons/" + id)
                .header("Authorization", "Bearer " + ownerToken)
                .exchange()
                .expectStatus().isNoContent();

        restTestClient.get()
                .uri("/api/echantillons/" + id)
                .header("Authorization", "Bearer " + ownerToken)
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    @DisplayName("PATCH /api/admin/utilisateurs/{id}/role - réservé aux ADMIN")
    void onlyAdminCanChangeRoles() {
        String techEmail = uniqueEmail("cible");
        String techToken = registerAndLogin(techEmail);
        long techId = utilisateurRepository.findByEmail(techEmail).orElseThrow().getId();

        String adminEmail = uniqueEmail("admin");
        String adminToken = registerAndLogin(adminEmail);

        // Un TECHNICIEN ne peut pas se promouvoir lui-même
        restTestClient.patch()
                .uri("/api/admin/utilisateurs/" + techId + "/role")
                .header("Authorization", "Bearer " + techToken)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"role\":\"ADMIN\"}")
                .exchange()
                .expectStatus().isForbidden();

        promote(adminEmail, Role.ADMIN);

        restTestClient.patch()
                .uri("/api/admin/utilisateurs/" + techId + "/role")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"role\":\"CHERCHEUR\"}")
                .exchange()
                .expectStatus().isNoContent();

        org.assertj.core.api.Assertions
                .assertThat(utilisateurRepository.findById(techId).orElseThrow().getRole())
                .isEqualTo(Role.CHERCHEUR);
    }
}
