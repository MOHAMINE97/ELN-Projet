package com.eln.repository;

import com.eln.model.Echantillon;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EchantillonRepository extends JpaRepository<Echantillon, Long> {
    Optional<Echantillon> findByReference(String reference);
    boolean existsByReference(String reference);

    @Override
    @EntityGraph(attributePaths = "proprietaire")
    Page<Echantillon> findAll(Pageable pageable);

    // Un TECHNICIEN ne voit que ses propres échantillons.
    @EntityGraph(attributePaths = "proprietaire")
    Page<Echantillon> findByProprietaireId(Long proprietaireId, Pageable pageable);
}
