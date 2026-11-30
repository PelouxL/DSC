package com.example.dds.controller;

import java.time.LocalDate;

import java.util.Optional;
import java.util.List;
import java.util.Map;

import java.nio.charset.StandardCharsets;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import com.example.dds.service.FactureService;

@Controller
public class ReservationController {

    private final LogementRepository logementRepo;
    private final AdherentRepository adherentRepo;
    private final ReservationRepository reservationRepo;

    private final FactureService factureService;

    public ReservationController(
        LogementRepository logementRepo,
        AdherentRepository adherentRepo,
        ReservationRepository reservationRepo,
        FactureService factureService) {

        this.logementRepo = logementRepo;
        this.adherentRepo = adherentRepo;
        this.reservationRepo = reservationRepo;
        this.factureService = factureService;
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
        model.addAttribute("plagesReservees", recupererPlagesReservees(id));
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

        Reservation reservationEnregistree = reservationRepo.save(reservation);

        return "redirect:/reservation/" + reservationEnregistree.getId() + "/facture";
    }

    // Réafficher le formulaire avec un message d'erreur
    private String afficherErreur(Model model, Logement logement, String message) {
        model.addAttribute("logement", logement);
        model.addAttribute("dateMinimum", LocalDate.now());
        model.addAttribute("plagesReservees", recupererPlagesReservees(logement.getId()));
        model.addAttribute("erreur", message);
        return "reservation";
    }

    // Afficher la facture après la réservation
    @GetMapping("/reservation/{id}/facture")
    public ResponseEntity<String> afficherFacture(@PathVariable Long id, Authentication authentication) {
        Optional<Reservation> reservationOpt = reservationRepo.findById(id);

        if (reservationOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Reservation reservation = reservationOpt.get();

        if (!aAccesFacture(reservation, authentication)) {
            return ResponseEntity.status(403).build();
        }

        String xml = factureService.genererXml(id);
        String html = factureService.genererHtml(xml);

        return ResponseEntity.ok().contentType(new MediaType("text", "html", StandardCharsets.UTF_8)).body(html);
    }

    // Télécharger la facture
    @GetMapping("/reservation/{id}/facture/xml")
    public ResponseEntity<byte[]> telechargerFactureXml(@PathVariable Long id, Authentication authentication) {
        Optional<Reservation> reservationOpt = reservationRepo.findById(id);

        if (reservationOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Reservation reservation = reservationOpt.get();

        if (!aAccesFacture(reservation, authentication)) {
            return ResponseEntity.status(403).build();
        }

        String xml = factureService.genererXml(id);
        byte[] contenu = xml.getBytes(StandardCharsets.UTF_8);

        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_XML)
            .header(
                HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"facture-" + id + ".xml\""
            )
            .body(contenu);
    }

    // Télécharger la facture en PDF
    @GetMapping("/reservation/{id}/facture/pdf")
    public ResponseEntity<byte[]> telechargerFacturePdf(@PathVariable Long id, Authentication authentication) {
        Optional<Reservation> reservationOpt = reservationRepo.findById(id);

        if (reservationOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Reservation reservation = reservationOpt.get();

        if (!aAccesFacture(reservation, authentication)) {
            return ResponseEntity.status(403).build();
        }

        String xml = factureService.genererXml(id);
        String html = factureService.genererHtml(xml);
        byte[] contenu = factureService.genererPdf(html);

        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_PDF)
            .header(
                HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"facture-" + id + ".pdf\""
            )
            .body(contenu);
    }

    // Empêche d'accéder à une facture qui ne nous concerne pas
    private boolean aAccesFacture(Reservation reservation, Authentication authentication) {
        String email = authentication.getName();
        boolean estLocataire = reservation.getLocataire().getEmail().equals(email);
        boolean estProprietaire = reservation.getLogement().getProprietaire().getEmail().equals(email);
        return estLocataire || estProprietaire;
    }

    private List<Map<String, String>> recupererPlagesReservees(Long logementId) {
        return reservationRepo.findByLogement_IdOrderByDateDebutAsc(logementId)
            .stream()
            .filter(r -> r.getDateDebut() != null && r.getDateFin() != null)
            .map(r -> Map.of(
                "debut", r.getDateDebut().toString(),
                "fin", r.getDateFin().toString()
            ))
            .toList();
    }
}