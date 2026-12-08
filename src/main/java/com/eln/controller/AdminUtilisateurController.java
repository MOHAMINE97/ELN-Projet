package com.eln.controller;

import com.eln.dto.AdminUtilisateurDTO;
import com.eln.exception.ResourceNotFoundException;
import com.eln.model.Enums.Role;
import com.eln.model.Utilisateur;
import com.eln.repository.UtilisateurRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedModel;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/utilisateurs")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Administration", description = "Gestion des utilisateurs (rôle ADMIN requis)")
public class AdminUtilisateurController {

    private final UtilisateurRepository utilisateurRepository;

    public AdminUtilisateurController(UtilisateurRepository utilisateurRepository) {
        this.utilisateurRepository = utilisateurRepository;
    }

    @Getter
    @Setter
    public static class ChangerRoleRequest {
        @NotNull
        private Role role;
    }

    @GetMapping
    public ResponseEntity<PagedModel<AdminUtilisateurDTO.Response>> listerUtilisateurs(
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.ASC) Pageable pageable) {
        var utilisateurs = utilisateurRepository.findAll(pageable)
                .map(utilisateur -> new AdminUtilisateurDTO.Response(
                        utilisateur.getId(),
                        utilisateur.getEmail(),
                        utilisateur.getNom(),
                        utilisateur.getRole()));
        return ResponseEntity.ok(new PagedModel<>(utilisateurs));
    }

    @PatchMapping("/{id}/role")
    @Transactional
    public ResponseEntity<Void> changerRole(@PathVariable Long id,
                                            @Valid @RequestBody ChangerRoleRequest request) {
        Utilisateur utilisateur = utilisateurRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable : id=" + id));
        utilisateur.setRole(request.getRole());
        return ResponseEntity.noContent().build();
    }
}
