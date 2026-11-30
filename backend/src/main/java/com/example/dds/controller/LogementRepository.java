package com.example.dds.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LogementRepository extends JpaRepository<Logement, Long> {

    boolean existsByAdresse(Adresse adresse);

    List<Logement> findByProprietaire(Adherent proprietaire);

    @Query("""
        SELECT l FROM Logement l
        WHERE (:voyageurs IS NULL OR (COALESCE(l.nbLitSimple, 0) + COALESCE(l.nbLitDouble, 0) * 2) >= :voyageurs)
        AND (:prixMin IS NULL OR l.montantParNuit >= :prixMin)
        AND (:prixMax IS NULL OR l.montantParNuit <= :prixMax)
        AND (
            :dateDebut IS NULL OR :dateFin IS NULL OR NOT EXISTS (
                SELECT r FROM Reservation r
                WHERE r.logement = l
                AND r.dateDebut < :dateFin
                AND r.dateFin > :dateDebut
            )
        )
        AND (:nbLitSimpleMin IS NULL OR COALESCE(l.nbLitSimple, 0) >= :nbLitSimpleMin)
        AND (:nbLitDoubleMin IS NULL OR COALESCE(l.nbLitDouble, 0) >= :nbLitDoubleMin)
        AND (:surfaceHabitableMin IS NULL OR l.surfaceHabitable >= :surfaceHabitableMin)
        AND (:surfaceTotaleMin IS NULL OR l.surfaceTotale >= :surfaceTotaleMin)
        AND (:nbEtagesMax IS NULL OR l.nbEtages <= :nbEtagesMax)
        AND (:distanceRouteMax IS NULL OR l.distanceRoute <= :distanceRouteMax)
        AND (:exposition IS NULL OR LOWER(l.exposition) LIKE LOWER(CONCAT('%', :exposition, '%')))
        AND (
            :climatisation IS NULL
            OR (:climatisation = 'any' AND l.climatisation IS NOT NULL)
            OR l.climatisation = :climatisation
        )
        AND (
            :chauffage IS NULL
            OR (:chauffage = 'any' AND l.chauffage IS NOT NULL)
            OR l.chauffage = :chauffage
        )
        AND (:piscine IS NULL OR l.piscine = :piscine)
        AND (:piscineCouverte IS NULL OR l.piscineCouverte = :piscineCouverte)
        AND (:piscineType IS NULL OR l.piscineType = :piscineType)
        AND (:piscineNettoyage IS NULL OR l.piscineNettoyage = :piscineNettoyage)
        AND (:garage IS NULL OR l.garage = :garage)
        AND (:garageHauteurMin IS NULL OR (l.garage = true AND l.garageHauteur >= :garageHauteurMin))
        AND (:wifi IS NULL OR l.wifi = :wifi)
        AND (:television IS NULL OR l.television = :television)
        AND (:balcon IS NULL OR l.balcon = :balcon)
        AND (:salleDeBainEtWcSepares IS NULL OR l.salleDeBainEtWcSepares = :salleDeBainEtWcSepares)
        AND (:animauxAutorises IS NULL OR l.animauxAutorises = :animauxAutorises)
        AND (:amenagementPersonneAMobiliteReduite IS NULL OR l.amenagementPersonneAMobiliteReduite = :amenagementPersonneAMobiliteReduite)
    """)
    Page<Logement> rechercherLogements(
            @Param("dateDebut") LocalDate dateDebut,
            @Param("dateFin") LocalDate dateFin,
            @Param("voyageurs") Integer voyageurs,
            @Param("prixMin") Integer prixMin,
            @Param("prixMax") Integer prixMax,
            @Param("nbLitSimpleMin") Integer nbLitSimpleMin,
            @Param("nbLitDoubleMin") Integer nbLitDoubleMin,
            @Param("surfaceHabitableMin") Integer surfaceHabitableMin,
            @Param("surfaceTotaleMin") Integer surfaceTotaleMin,
            @Param("nbEtagesMax") Integer nbEtagesMax,
            @Param("distanceRouteMax") Integer distanceRouteMax,
            @Param("exposition") String exposition,
            @Param("climatisation") String climatisation,
            @Param("chauffage") String chauffage,
            @Param("piscine") Boolean piscine,
            @Param("piscineCouverte") Boolean piscineCouverte,
            @Param("piscineType") String piscineType,
            @Param("piscineNettoyage") String piscineNettoyage,
            @Param("garage") Boolean garage,
            @Param("garageHauteurMin") Integer garageHauteurMin,
            @Param("wifi") Boolean wifi,
            @Param("television") Boolean television,
            @Param("balcon") Boolean balcon,
            @Param("salleDeBainEtWcSepares") Boolean salleDeBainEtWcSepares,
            @Param("animauxAutorises") Boolean animauxAutorises,
            @Param("amenagementPersonneAMobiliteReduite") Boolean amenagementPersonneAMobiliteReduite,
            Pageable pageable);
}