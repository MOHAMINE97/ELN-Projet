package com.eln.controller;

import com.eln.dto.EchantillonDTO;
import com.eln.dto.EtapeProcedeDTO;
import com.eln.dto.ResultatCaracterisationDTO;
import com.eln.security.UserPrincipal;
import com.eln.service.EchantillonService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedModel;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping("/api/echantillons")
@Tag(name = "Échantillons", description = "Gestion des échantillons, étapes de procédé et résultats de caractérisation")
public class EchantillonController {

    private final EchantillonService echantillonService;

    public EchantillonController(EchantillonService echantillonService) {
        this.echantillonService = echantillonService;
    }

    @PostMapping
    public ResponseEntity<EchantillonDTO.DetailResponse> creer(
            @Valid @RequestBody EchantillonDTO.CreateRequest request,
            @AuthenticationPrincipal UserPrincipal utilisateur) {
        EchantillonDTO.DetailResponse cree = echantillonService.creer(request, utilisateur.getId());
        return ResponseEntity.created(URI.create("/api/echantillons/" + cree.getId())).body(cree);
    }

    @GetMapping
    public ResponseEntity<PagedModel<EchantillonDTO.SummaryResponse>> listerTous(
            @PageableDefault(size = 20, sort = "dateCreation", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(new PagedModel<>(echantillonService.listerTous(pageable)));
    }

    @GetMapping("/mine")
    public ResponseEntity<PagedModel<EchantillonDTO.SummaryResponse>> mesEchantillons(
            @AuthenticationPrincipal UserPrincipal utilisateur,
            @PageableDefault(size = 20, sort = "dateCreation", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(new PagedModel<>(
                echantillonService.listerParProprietaire(utilisateur.getId(), pageable)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<EchantillonDTO.DetailResponse> obtenirDetail(
            @PathVariable Long id, @AuthenticationPrincipal UserPrincipal utilisateur) {
        return ResponseEntity.ok(echantillonService.obtenirDetail(id,utilisateur));
    }

    @PostMapping("/{id}/etapes")
    public ResponseEntity<EtapeProcedeDTO.Response> ajouterEtape(
            @PathVariable Long id,
            @Valid @RequestBody EtapeProcedeDTO.Request request,
            @AuthenticationPrincipal UserPrincipal utilisateur) {
        return ResponseEntity.status(HttpStatus.CREATED).body(echantillonService.ajouterEtape(id, request,utilisateur));
    }

    @PostMapping("/{id}/resultats")
    public ResponseEntity<ResultatCaracterisationDTO.Response> ajouterResultat(
            @PathVariable Long id,
            @Valid @RequestBody ResultatCaracterisationDTO.Request request,
            @AuthenticationPrincipal UserPrincipal utilisateur) {
        return ResponseEntity.status(HttpStatus.CREATED).body(echantillonService.ajouterResultat(id, request,utilisateur));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable Long id) {
        echantillonService.supprimer(id);
        return ResponseEntity.noContent().build();
    }
}
