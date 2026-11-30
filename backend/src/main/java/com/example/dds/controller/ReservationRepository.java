package com.example.dds.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    List<Reservation> findByLogement_IdAndDateDebutLessThanAndDateFinGreaterThan(
        Long logementId,
        LocalDate dateFin,
        LocalDate dateDebut
    );

    List<Reservation> findByLogement_IdOrderByDateDebutAsc(Long logementId);

    List<Reservation> findByLocataireOrderByDateDebutDesc(Adherent locataire);

    List<Reservation> findByLogement_ProprietaireOrderByDateDebutAsc(Adherent proprietaire);
}