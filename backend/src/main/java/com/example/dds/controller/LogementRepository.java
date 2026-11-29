package com.example.dds.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LogementRepository extends JpaRepository<Logement, Long> {
    
    boolean existsByAdresse(Adresse adresse);

    // Version 1 : filtre uniquement sur la capacité (compile tout de suite)
    @Query("""
        SELECT l FROM Logement l
        WHERE (COALESCE(l.nbLitSimple, 0) + COALESCE(l.nbLitDouble, 0) * 2) >= :voyageurs
    """)
    Page<Logement> rechercherParCapacite(@Param("voyageurs") int voyageurs, Pageable pageable);

    @Query("""
        SELECT l FROM Logement l
        WHERE (:voyageurs IS NULL OR (COALESCE(l.nbLitSimple, 0) + COALESCE(l.nbLitDouble, 0) * 2) >= :voyageurs)
        AND (:prixMin IS NULL OR l.montantParNuit >= :prixMin)
        AND (:prixMax IS NULL OR l.montantParNuit <= :prixMax)
    """)
    Page<Logement> rechercherLogements(
            @Param("voyageurs") Integer voyageurs,
            @Param("prixMin") Integer prixMin,
            @Param("prixMax") Integer prixMax,
            Pageable pageable);

            
    List<Logement> findByProprietaire(Adherent proprietaire);


}