package com.example.dds.controller;

import java.time.LocalDate;
import java.util.Optional;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;

@Controller
public class ReservationController {

    private final LogementRepository logementRepo;
    private final AdherentRepository adherentRepo;
    private final ReservationRepository reservationRepo;

    public ReservationController(
        LogementRepository logementRepo,
        AdherentRepository adherentRepo,
        ReservationRepository reservationRepo) {

        this.logementRepo = logementRepo;
        this.adherentRepo = adherentRepo;
        this.reservationRepo = reservationRepo;
    }

    // Afficher le formulaire de réservation
    @GetMapping("/reservation/{id}")
    public String afficherReservation(
        @PathVariable Long id,
        @RequestParam(required = false, defaultValue = "false") boolean success,
        Model model) {

        Optional<Logement> logementOpt = logementRepo.findById(id);
        if (logementOpt.isEmpty()) {
            return "redirect:/logement";
        }
        model.addAttribute("logement", logementOpt.get());
        model.addAttribute("dateMinimum", LocalDate.now());
        model.addAttribute("success", success);
        return "reservation";
    }

    // Enregistrer une réservation
    @PostMapping("/reservation/{id}")
    public String reserver(
        @PathVariable Long id,
        @RequestParam LocalDate dateDebut,
        @RequestParam LocalDate dateFin,
        @RequestParam("voyageurs") Integer nombreVoyageurs,
        Authentication authentication,
        Model model) {

        Optional<Logement> logementOpt = logementRepo.findById(id);

        if (logementOpt.isEmpty()) {
            return "redirect:/logement";
        }

        Logement logement = logementOpt.get();

        // Vérifier les dates
        if (dateDebut.isBefore(LocalDate.now())) {
            return afficherErreur(model, logement, "La date d'arrivée ne peut pas être dans le passé.");
        }

        if (!dateFin.isAfter(dateDebut)) {
            return afficherErreur(model, logement, "La date de départ doit être après la date d'arrivée.");
        }

        // Vérifier le nombre de voyageurs
        if (nombreVoyageurs == null || nombreVoyageurs <= 0) {
            return afficherErreur(model, logement, "Le nombre de voyageurs doit être supérieur à zéro.");
        }

        // Vérifier que le logement est disponible
        boolean dejaReserve = !reservationRepo
            .findByLogement_IdAndDateDebutLessThanAndDateFinGreaterThan(id, dateFin, dateDebut)
            .isEmpty();

        if (dejaReserve) {
            return afficherErreur(model, logement, "Ce logement est déjà réservé sur cette période.");
        }

        // Récupérer l'adhérent connecté
        String email = authentication.getName();
        Optional<Adherent> adherentOpt = adherentRepo.findByEmail(email);
        if (adherentOpt.isEmpty()) {
            return "redirect:/formConnexion";
        }

        // Créer et enregistrer la réservation
        Reservation reservation = new Reservation();

        reservation.setLocataire(adherentOpt.get());
        reservation.setLogement(logement);
        reservation.setDateDebut(dateDebut);
        reservation.setDateFin(dateFin);
        reservation.setNombreVoyageurs(nombreVoyageurs);
        reservation.setMontantParNuit(logement.getMontantParNuit());

        reservationRepo.save(reservation);

        return "redirect:/reservation/" + id + "?success=true";
    }

    // Réafficher le formulaire avec un message d'erreur
    private String afficherErreur(Model model, Logement logement, String message) {
        model.addAttribute("logement", logement);
        model.addAttribute("dateMinimum", LocalDate.now());
        model.addAttribute("erreur", message);
        return "reservation";
    }
}