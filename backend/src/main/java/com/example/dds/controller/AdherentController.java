package com.example.dds.controller;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;

import com.example.dds.secu.AdherentService;

import org.springframework.ui.Model;

import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;


@Controller 
public class AdherentController {
 
    private final AdherentService adherentService;


    @Autowired 
    AdherentRepository adherentRepo;

    @Autowired 
    AdresseRepository adresseRepo;

    @Autowired 
    ReservationRepository reservationRepo;

    @Autowired 
    LogementRepository logementRepo;

    AdherentController(AdherentService adherentService) {
        this.adherentService = adherentService;
    }

    /*
    @GetMapping("/deconnection")
    public String deconnection(HttpSession session, Model model) {
        if(model.getAttribute("utilisateur") != null){
           model.setAttribute("utilisateur", null);
        }
        return "redirect:/";
    }
    */

    @GetMapping("/formConnexion")
    public String Connexion() {
        return "connexion";
    }

    @GetMapping("/formInscription")
    public String Inscription() {
        return "inscription";
    }

    @PostMapping("/formInscription")
    public String verifInscription(@ModelAttribute Adherent adherent, Model model) {

        if (adherent.getEmail() != null) {
            adherent.setEmail(adherent.getEmail().trim());
        }
        if (adherent.getTelephone() != null) {
            adherent.setTelephone(adherent.getTelephone().trim());
        }

        if (adherentRepo.existsByEmail(adherent.getEmail())) {
            model.addAttribute("error", "Cet email est déjà associé à un compte.");
            return "inscription";
        }

        if (adherent.getTelephone() != null && !adherent.getTelephone().isBlank()
                && adherentRepo.existsByTelephone(adherent.getTelephone())) {
            model.addAttribute("error", "Ce numéro de téléphone est déjà associé à un compte.");
            return "inscription";
        }

        try {
            adherent.setRole("USER");
            adherentService.setComputingDerivedPassword(adherent, adherent.getMdp());
            adherentRepo.save(adherent);
        } catch (DataIntegrityViolationException e) {
            model.addAttribute("error", "Un compte existe déjà avec cet email ou ce numéro de téléphone.");
            return "inscription";
        }

        return "redirect:/formConnexion";
    }

    @GetMapping("/profil")
    public String afficherProfil(Authentication authentication, Model model) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/formConnexion";
        }

        Optional<Adherent> adherentOpt = adherentRepo.findByEmail(authentication.getName());
        if (adherentOpt.isEmpty()) {
            return "redirect:/formConnexion";
        }

        Adherent adherent = adherentOpt.get();
        List<Reservation> mesReservations = reservationRepo.findByLocataireOrderByDateDebutDesc(adherent);
        List<Logement> mesLogements = logementRepo.findByProprietaire(adherent);

        List<Reservation> reservationsLogements =
                reservationRepo.findByLogement_ProprietaireOrderByDateDebutAsc(adherent);
        Map<Long, List<Reservation>> reservationsParLogement = reservationsLogements.stream()
                .collect(Collectors.groupingBy(r -> r.getLogement().getId()));

        model.addAttribute("adherent", adherent);
        model.addAttribute("mesReservations", mesReservations);
        model.addAttribute("mesLogements", mesLogements);
        model.addAttribute("reservationsParLogement", reservationsParLogement);

        return "profil";
    }

    // Mettre à jour les informations du profil
    @PostMapping("/profil")
    public String modifierProfil(
            @RequestParam String prenom,
            @RequestParam String nom,
            @RequestParam(required = false) String telephone,
            @RequestParam(required = false) Integer numero,
            @RequestParam(required = false) String voie,
            @RequestParam(required = false) String codePostal,
            @RequestParam(required = false) String ville,
            @RequestParam(required = false) String nouveauMdp,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/formConnexion";
        }

        Optional<Adherent> adherentOpt = adherentRepo.findByEmail(authentication.getName());
        if (adherentOpt.isEmpty()) {
            return "redirect:/formConnexion";
        }

        Adherent adherent = adherentOpt.get();
        adherent.setPrenom(prenom);
        adherent.setNom(nom);
        adherent.setTelephone(telephone);

        // Mise à jour ou création de l'adresse uniquement si au moins un champ est renseigné
        boolean aUneAdresse = numero != null
                || (voie != null && !voie.isBlank())
                || (codePostal != null && !codePostal.isBlank())
                || (ville != null && !ville.isBlank());

        if (aUneAdresse || adherent.getAdresse() != null) {
            Adresse adresse = adherent.getAdresse() != null ? adherent.getAdresse() : new Adresse();
            adresse.setNumero(numero);
            adresse.setVoie(voie);
            adresse.setCodePostal(codePostal);
            adresse.setVille(ville);
            adherent.setAdresse(adresse);
        }

        // Mise à jour du mot de passe uniquement si un nouveau est saisi
        if (nouveauMdp != null && !nouveauMdp.isBlank()) {
            adherentService.setComputingDerivedPassword(adherent, nouveauMdp);
        }

        adherentRepo.save(adherent);
        redirectAttributes.addFlashAttribute("success", "Vos informations ont bien été mises à jour.");

        return "redirect:/profil";
    }

    @PostMapping("/profil/reservation/{id}/annuler")
    public String annulerReservationDepuisProfil(
            @PathVariable Long id,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return "redirect:/formConnexion";
        }

        Optional<Adherent> adherentOpt = adherentRepo.findByEmail(authentication.getName());
        if (adherentOpt.isEmpty()) {
            return "redirect:/formConnexion";
        }

        Optional<Reservation> reservationOpt = reservationRepo.findById(id);
        if (reservationOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("erreur", "Réservation introuvable.");
            return "redirect:/profil";
        }

        Reservation reservation = reservationOpt.get();
        Adherent adherent = adherentOpt.get();

        if (reservation.getLocataire() == null
                || reservation.getLocataire().getId() != adherent.getId()) {
            redirectAttributes.addFlashAttribute("erreur", "Vous ne pouvez pas annuler cette réservation.");
            return "redirect:/profil";
        }

        reservationRepo.delete(reservation);
        redirectAttributes.addFlashAttribute("success", "Votre réservation a bien été annulée.");

        return "redirect:/profil";
    }
}
