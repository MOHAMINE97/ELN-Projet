package com.eln.config;

import com.eln.model.Enums.Role;
import com.eln.model.Utilisateur;
import com.eln.repository.UtilisateurRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Crée (ou remet à jour) un compte ADMIN au démarrage, uniquement avec le profil "ci".
 * Sert aux tests de bout en bout (Newman). Ne jamais activer ce profil en production.
 */
@Component
@Profile("ci")
public class CiAdminInitializer implements CommandLineRunner {

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String motDePasse;

    public CiAdminInitializer(UtilisateurRepository utilisateurRepository,
                              PasswordEncoder passwordEncoder,
                              @Value("${ADMIN_EMAIL:}") String email,
                              @Value("${ADMIN_PASSWORD:}") String motDePasse) {
        this.utilisateurRepository = utilisateurRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.motDePasse = motDePasse;
    }

    @Override
    public void run(String... args) {
        if (email.isBlank() || motDePasse.isBlank()) {
            throw new IllegalStateException(
                "Profil 'ci' actif : ADMIN_EMAIL et ADMIN_PASSWORD doivent être définis.");
        }
        Utilisateur admin = utilisateurRepository.findByEmail(email).orElseGet(Utilisateur::new);
        admin.setEmail(email);
        admin.setNom("Admin CI");
        admin.setMotDePasseHash(passwordEncoder.encode(motDePasse));
        admin.setRole(Role.ADMIN);
        utilisateurRepository.save(admin);
    }
}
