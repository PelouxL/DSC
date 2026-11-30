package com.example.dds.controller;

import java.util.HashMap;
import java.util.Map;
import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.time.LocalDate;
import java.util.List;

import java.io.IOException;
import org.springframework.web.multipart.MultipartFile;
import com.example.dds.service.ImageStorageService;

import com.example.dds.service.LlmService;
import com.example.dds.service.LogementFiltre;
import com.example.dds.service.LogementService;
import com.example.dds.controller.Reservation;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.ui.Model;
import org.springframework.security.core.Authentication;
import org.springframework.data.domain.Page;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller 
public class LogementController {

    @Autowired
    private ImageStorageService imageStorageService;

    @Autowired
    private LogementRepository repo;

    @Autowired
    private LlmService llmService;

    @Autowired
    private LogementService logementService;

    @Autowired
    private AdresseRepository adresseRepo;

    @Autowired 
    private LogementRepository logementRepo;

    @Autowired
    private AdherentRepository adherentRepo;

    @Autowired
    private ReservationRepository reservationRepo;



    private static final Set<String> PISCINE_TYPES_VALIDES = Set.of("creusee", "semi-enteree", "gonflable");
    private static final Set<String> PISCINE_NETTOYAGES_VALIDES = Set.of("chlore", "brome", "sel");
    private static final Set<String> CLIM_VALIDES = Set.of("fixe", "mobile");
    private static final Set<String> CHAUFFAGES_VALIDES = Set.of(
            "electrique", "gaz", "fioul", "pompe a chaleur", "bois", "collectif", "geothermie");

    // Affiche la page avec le formulaire (déplacé depuis HomeController)
    @GetMapping("/creeLogement")
    public String creeLogement() {
        return "creeLogement";
    }

    @GetMapping("/formLogement")
    public String afficherFormulaireManuel() {
        return "formLogement";
    }

    // Réceptionne les données quand l'utilisateur clique sur "Valider"
    @PostMapping("/ajouter-logement")
    public String traiterNouveauLogement(@RequestParam("description") String description, Model model) {
        
        Map<String, Object> logement = llmService.analyserLogementViaPython(description);

        model.addAttribute("logement", logement);

        System.out.println("Réponse de Flask et de l'IA : "+logement);
    
        return "formLogement";
    }

  @GetMapping("/logement")
    public String logement(
            @RequestParam(defaultValue = "1") int page,
            @ModelAttribute("filtre") LogementFiltre filtre,
            Model model) {

        if (page < 1) {
            return "redirect:/logement";
        }

        filtre.normaliser();
        boolean enRecherche = filtre.estActif();

        Page<Logement> resultats = enRecherche
                ? logementService.rechercherLogements(filtre, page)
                : logementService.getLogements(page);

        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", resultats.getTotalPages());
        model.addAttribute("totalElements", resultats.getTotalElements());
        model.addAttribute("logements", resultats.getContent());
        model.addAttribute("enRecherche", enRecherche);
        model.addAttribute("filtre", filtre);

        return "logement";
    }

    /*
    @GetMapping("/logement/{id}")
    public String afficheCarte(@PathVariable long id, Authentication authentication, Model m) {
        Optional<Logement> opt = repo.findById(id);
        if (opt.isEmpty()) {
            return "redirect:/logement?error=Logement introuvable";
        } else {
            Logement l = opt.get();
            m.addAttribute("logement", l);
            m.addAttribute("estProprietaire", estProprietaire(l, authentication));
            return "detail_logement";
        }
    }
    */

    @GetMapping("/logement/{id}")
    public String afficheCarte(@PathVariable long id, Authentication authentication, Model m) {
        Optional<Logement> opt = repo.findById(id);
        if (opt.isEmpty()) {
            return "redirect:/logement?error=Logement introuvable";
        }

        Logement l = opt.get();
        m.addAttribute("logement", l);
        m.addAttribute("estProprietaire", estProprietaire(l, authentication));

        List<Map<String, String>> plagesReservees = reservationRepo
                .findByLogement_IdOrderByDateDebutAsc(id)
                .stream()
                .filter(r -> r.getDateDebut() != null && r.getDateFin() != null)
                .map(r -> Map.of(
                        "debut", r.getDateDebut().toString(),
                        "fin", r.getDateFin().toString()
                ))
                .toList();

        m.addAttribute("plagesReservees", plagesReservees);
        return "detail_logement";
    }

    /* --------------- MODIFIER UN LOGEMENT --------------------- */
    @GetMapping("/logement/{id}/modifier")
    public String afficherModification(@PathVariable long id, Authentication authentication, Model model) {
        Optional<Logement> opt = repo.findById(id);
        if (opt.isEmpty()) {
            return "redirect:/logement";
        }

        Logement logement = opt.get();
        if (!estProprietaire(logement, authentication)) {
            return "redirect:/logement/" + id;
        }

        model.addAttribute("logement", logement);
        return "modifier_logement";
    }

  

    // Enregistrer les modifications
    @PostMapping("/logement/{id}/modifier")
    public String enregistrerModification(
            @PathVariable long id,
            @ModelAttribute Logement formLogement,
            @RequestParam(required = false) Integer numVoie,
            @RequestParam(required = false) String voie,
            @RequestParam(required = false) String codePostal,
            @RequestParam(required = false) String ville,
            @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
            @RequestParam(value = "supprimerImage", required = false) Boolean supprimerImage,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {

            Optional<Logement> opt = repo.findById(id);
            if (opt.isEmpty()) {
                return "redirect:/logement";
            }

            Logement existant = opt.get();
            if (!estProprietaire(existant, authentication)) {
                return "redirect:/logement/" + id;
            }

            String erreur = validerLogement(formLogement, numVoie, voie, codePostal, ville);
            if (erreur != null) {
                formLogement.setId(id);
                formLogement.setImageUrl(existant.getImageUrl());
                Adresse adresseTemp = new Adresse();
                adresseTemp.setNumero(numVoie);
                adresseTemp.setVoie(voie);
                adresseTemp.setCodePostal(codePostal);
                adresseTemp.setVille(ville);
                formLogement.setAdresse(adresseTemp);

                model.addAttribute("logement", formLogement);
                model.addAttribute("erreur", erreur);
                return "modifier_logement";
            }

            // Gestion de la photo (suppression, remplacement ou conservation)
            if (Boolean.TRUE.equals(supprimerImage)) {
                imageStorageService.supprimerImageLogement(existant.getImageUrl());
                existant.setImageUrl(null);
            } else if (imageFile != null && !imageFile.isEmpty()) {
                try {
                    String nouvelleUrl = imageStorageService.enregistrerImageLogement(imageFile);
                    imageStorageService.supprimerImageLogement(existant.getImageUrl());
                    existant.setImageUrl(nouvelleUrl);
                } catch (IllegalArgumentException | IOException e) {
                    formLogement.setId(id);
                    formLogement.setImageUrl(existant.getImageUrl());
                    model.addAttribute("logement", formLogement);
                    model.addAttribute("erreur", e.getMessage());
                    return "modifier_logement";
                }
            }

        // Informations générales
        existant.setNom(nettoyerTexte(formLogement.getNom()));
        existant.setType(nettoyerTexte(formLogement.getType()));
        existant.setDescription(nettoyerTexte(formLogement.getDescription()));
        existant.setMontantParNuit(formLogement.getMontantParNuit());

        // Capacité et surfaces
        existant.setNbLitSimple(formLogement.getNbLitSimple() != null ? formLogement.getNbLitSimple() : 0);
        existant.setNbLitDouble(formLogement.getNbLitDouble() != null ? formLogement.getNbLitDouble() : 0);
        existant.setNbEtages(formLogement.getNbEtages());
        existant.setSurfaceHabitable(formLogement.getSurfaceHabitable());
        existant.setSurfaceTotale(formLogement.getSurfaceTotale());

        // Piscine : cohérence stricte avec la DTD et la BDD
        boolean aPiscine = Boolean.TRUE.equals(formLogement.getPiscine());
        existant.setPiscine(aPiscine);
        if (aPiscine) {
            existant.setPiscineCouverte(Boolean.TRUE.equals(formLogement.getPiscineCouverte()));
            existant.setPiscineType(nettoyerTexte(formLogement.getPiscineType()));
            existant.setPiscineNettoyage(nettoyerTexte(formLogement.getPiscineNettoyage()));
        } else {
            existant.setPiscineCouverte(null);
            existant.setPiscineType(null);
            existant.setPiscineNettoyage(null);
        }

        // Équipements et confort
        existant.setClimatisation(nettoyerTexte(formLogement.getClimatisation()));
        existant.setChauffage(nettoyerTexte(formLogement.getChauffage()));
        existant.setSalleDeBainEtWcSepares(Boolean.TRUE.equals(formLogement.getSalleDeBainEtWcSepares()));
        existant.setTelevision(Boolean.TRUE.equals(formLogement.getTelevision()));
        existant.setWifi(Boolean.TRUE.equals(formLogement.getWifi()));

        // Garage : nettoyage automatique si décoché
        boolean aGarage = Boolean.TRUE.equals(formLogement.getGarage());
        existant.setGarage(aGarage);
        existant.setGarageHauteur(aGarage ? formLogement.getGarageHauteur() : null);

        // Extérieur et accès
        existant.setDistanceRoute(formLogement.getDistanceRoute());
        existant.setBalcon(Boolean.TRUE.equals(formLogement.getBalcon()));
        existant.setExposition(nettoyerTexte(formLogement.getExposition()));
        existant.setAnimauxAutorises(Boolean.TRUE.equals(formLogement.getAnimauxAutorises()));
        existant.setAmenagementPersonneAMobiliteReduite(
                Boolean.TRUE.equals(formLogement.getAmenagementPersonneAMobiliteReduite()));

        // Adresse
        Integer numeroFinal = numVoie != null ? numVoie : 0;
        String voieFinale = voie.trim();
        String cpFinal = codePostal.trim();
        String villeFinale = ville.trim();

        Adresse adresse = adresseRepo
                .findByNumeroAndVoieIgnoreCaseAndCodePostalAndVilleIgnoreCase(
                        numeroFinal, voieFinale, cpFinal, villeFinale)
                .orElseGet(() -> {
                    Adresse nouvelle = new Adresse();
                    nouvelle.setNumero(numeroFinal);
                    nouvelle.setVoie(voieFinale);
                    nouvelle.setCodePostal(cpFinal);
                    nouvelle.setVille(villeFinale);
                    return nouvelle;
                });
        existant.setAdresse(adresse);

        repo.save(existant);
        redirectAttributes.addFlashAttribute("success", "Les informations du logement ont été mises à jour.");
        return "redirect:/logement/" + id;
    }

    private String validerLogement(Logement l, Integer numVoie, String voie, String codePostal, String ville) {
        if (nettoyerTexte(l.getNom()) == null) {
            return "Le nom du logement est obligatoire.";
        }
        if (nettoyerTexte(l.getType()) == null) {
            return "Le type de logement est obligatoire.";
        }
        if (l.getMontantParNuit() == null || l.getMontantParNuit() < 0) {
            return "Le prix par nuit doit être supérieur ou égal à 0 €.";
        }

        // Adresse obligatoire
        if (numVoie == null || numVoie < 0 || nettoyerTexte(voie) == null
                || nettoyerTexte(codePostal) == null || nettoyerTexte(ville) == null) {
            return "L'adresse complète du logement (numéro, voie, code postal, ville) est obligatoire.";
        }

        // Capacité : au moins un couchage
        int litsSimples = l.getNbLitSimple() != null ? l.getNbLitSimple() : 0;
        int litsDoubles = l.getNbLitDouble() != null ? l.getNbLitDouble() : 0;
        if (litsSimples < 0 || litsDoubles < 0 || (litsSimples + litsDoubles) < 1) {
            return "Le logement doit comporter au moins un lit simple ou un lit double.";
        }

        // Surfaces et valeurs numériques positives
        if ((l.getNbEtages() != null && l.getNbEtages() < 0)
                || (l.getSurfaceHabitable() != null && l.getSurfaceHabitable() < 0)
                || (l.getSurfaceTotale() != null && l.getSurfaceTotale() < 0)
                || (l.getDistanceRoute() != null && l.getDistanceRoute() < 0)) {
            return "Les surfaces, étages et distances ne peuvent pas être négatifs.";
        }
        if (l.getSurfaceHabitable() != null && l.getSurfaceTotale() != null
                && l.getSurfaceTotale() < l.getSurfaceHabitable()) {
            return "La surface totale ne peut pas être inférieure à la surface habitable.";
        }

        // Règle Piscine (obligatoire pour facture.dtd et ENUM SQL)
        if (Boolean.TRUE.equals(l.getPiscine())) {
            String typePiscine = nettoyerTexte(l.getPiscineType());
            String nettoyagePiscine = nettoyerTexte(l.getPiscineNettoyage());
            if (typePiscine == null || !PISCINE_TYPES_VALIDES.contains(typePiscine)) {
                return "Veuillez sélectionner un type de piscine valide (creusée, semi-enterrée ou gonflable).";
            }
            if (nettoyagePiscine == null || !PISCINE_NETTOYAGES_VALIDES.contains(nettoyagePiscine)) {
                return "Veuillez sélectionner un mode de nettoyage valide pour la piscine (chlore, brome ou sel).";
            }
        }

        // Vérification des ENUM Climatisation et Chauffage
        String clim = nettoyerTexte(l.getClimatisation());
        if (clim != null && !CLIM_VALIDES.contains(clim)) {
            return "Le type de climatisation sélectionné est invalide.";
        }

        String chauffage = nettoyerTexte(l.getChauffage());
        if (chauffage != null && !CHAUFFAGES_VALIDES.contains(chauffage)) {
            return "Le type de chauffage sélectionné est invalide.";
        }

        // Règle Garage
        if (Boolean.TRUE.equals(l.getGarage()) && l.getGarageHauteur() != null && l.getGarageHauteur() <= 0) {
            return "La hauteur du garage doit être supérieure à 0 cm.";
        }

        return null;
    }

    @PostMapping("/logement/{id}/supprimer")
    public String supprimerLogement(
            @PathVariable long id,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        Optional<Logement> opt = repo.findById(id);
        if (opt.isEmpty()) {
            return "redirect:/logement";
        }

        Logement logement = opt.get();
        if (!estProprietaire(logement, authentication)) {
            return "redirect:/logement/" + id;
        }

        try {
            String ancienneImage = logement.getImageUrl();
            repo.delete(logement);
            imageStorageService.supprimerImageLogement(ancienneImage);
            redirectAttributes.addFlashAttribute("success", "Le logement a bien été supprimé.");
            redirectAttributes.addFlashAttribute("success", "Le logement a bien été supprimé.");
            return "redirect:/profil";
        } catch (DataIntegrityViolationException e) {
            redirectAttributes.addFlashAttribute("erreur",
                    "Impossible de supprimer ce logement car des réservations y sont associées.");
            return "redirect:/logement/" + id;
        }
    }

    private boolean estProprietaire(Logement logement, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return false;
        }
        return logement.getProprietaire() != null
                && logement.getProprietaire().getEmail().equals(authentication.getName());
    }

    private String nettoyerTexte(String valeur) {
        return (valeur == null || valeur.isBlank()) ? null : valeur.trim();
    }

    /* --------------------------------------------------------------------- */
    @PostMapping("/formLogement")
    public String enregistrerLogement(
            @ModelAttribute Logement logement,
            @RequestParam(required = false) Integer numVoie,
            @RequestParam(required = false) String voie,
            @RequestParam(required = false) String codePostal,
            @RequestParam(required = false) String ville,
            @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
            Authentication authentication,
            Model model
    ) {
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return "redirect:/formConnexion";
        }

        Optional<Adherent> adherentOpt = adherentRepo.findByEmail(authentication.getName());
        if (adherentOpt.isEmpty()) {
            return "redirect:/formConnexion";
        }

        // Nettoyage des champs dépendants avant validation
        if (!Boolean.TRUE.equals(logement.getPiscine())) {
            logement.setPiscine(false);
            logement.setPiscineCouverte(null);
            logement.setPiscineType(null);
            logement.setPiscineNettoyage(null);
        } else {
            logement.setPiscineCouverte(Boolean.TRUE.equals(logement.getPiscineCouverte()));
            logement.setPiscineType(nettoyerTexte(logement.getPiscineType()));
            logement.setPiscineNettoyage(nettoyerTexte(logement.getPiscineNettoyage()));
        }

        if (!Boolean.TRUE.equals(logement.getGarage())) {
            logement.setGarage(false);
            logement.setGarageHauteur(null);
        }

        logement.setNom(nettoyerTexte(logement.getNom()));
        logement.setType(nettoyerTexte(logement.getType()));
        logement.setDescription(nettoyerTexte(logement.getDescription()));
        logement.setClimatisation(nettoyerTexte(logement.getClimatisation()));
        logement.setChauffage(nettoyerTexte(logement.getChauffage()));
        logement.setExposition(nettoyerTexte(logement.getExposition()));

        // Validation métier, SQL ENUM et DTD
        String erreurValidation = validerLogement(logement, numVoie, voie, codePostal, ville);
        if (erreurValidation != null) {
            model.addAttribute("logement", convertirEnMapFormulaire(logement, numVoie, voie, codePostal, ville));
            model.addAttribute("erreur", erreurValidation);
            return "formLogement";
        }

        // Vérification de l'adresse
        Integer numeroFinal = numVoie != null ? numVoie : 0;
        String voieFinale = voie.trim();
        String cpFinal = codePostal.trim();
        String villeFinale = ville.trim();

        Adresse adresse = adresseRepo
                .findByNumeroAndVoieIgnoreCaseAndCodePostalAndVilleIgnoreCase(
                        numeroFinal, voieFinale, cpFinal, villeFinale
                )
                .orElseGet(() -> {
                    Adresse nouvelle = new Adresse();
                    nouvelle.setNumero(numeroFinal);
                    nouvelle.setVoie(voieFinale);
                    nouvelle.setCodePostal(cpFinal);
                    nouvelle.setVille(villeFinale);
                    return nouvelle;
                });

        // Vérification de doublon d'adresse
        if (adresse.getId() != null && repo.existsByAdresse(adresse)) {
            model.addAttribute("logement", convertirEnMapFormulaire(logement, numVoie, voie, codePostal, ville));
            model.addAttribute("erreur", "Un logement est déjà enregistré à cette adresse.");
            return "formLogement";
        }

        // Enregistrement de la photo optionnelle
        if (imageFile != null && !imageFile.isEmpty()) {
            try {
                String imageUrl = imageStorageService.enregistrerImageLogement(imageFile);
                logement.setImageUrl(imageUrl);
            } catch (IllegalArgumentException | IOException e) {
                model.addAttribute("logement", convertirEnMapFormulaire(logement, numVoie, voie, codePostal, ville));
                model.addAttribute("erreur", e.getMessage());
                return "formLogement";
            }
        }

        logement.setAdresse(adresse);
        logement.setProprietaire(adherentOpt.get());

        if (logement.getSecteurId() == null) {
            logement.setSecteurId(1);
        }

        repo.save(logement);
        return "redirect:/logement";
    }

    private Map<String, Object> convertirEnMapFormulaire(
            Logement l, Integer numVoie, String voie, String codePostal, String ville) {
        Map<String, Object> map = new HashMap<>();
        map.put("nom", l.getNom());
        map.put("description", l.getDescription());
        map.put("montant_par_nuit", l.getMontantParNuit());
        map.put("type", l.getType());
        map.put("nb_etages", l.getNbEtages());
        map.put("surface_habitable", l.getSurfaceHabitable());
        map.put("surface_totale", l.getSurfaceTotale());
        map.put("distance_route", l.getDistanceRoute());
        map.put("nb_lits_simples", l.getNbLitSimple());
        map.put("nb_lits_doubles", l.getNbLitDouble());
        map.put("salle_de_bain_et_WC_separes", l.getSalleDeBainEtWcSepares());
        map.put("animaux_autorises", l.getAnimauxAutorises());
        map.put("aménagement_personne_a_mobilite_reduite", l.getAmenagementPersonneAMobiliteReduite());
        map.put("television", l.getTelevision());
        map.put("Wi-Fi", l.getWifi());
        map.put("balcon", l.getBalcon());
        map.put("climatisation", l.getClimatisation());
        map.put("chauffage", l.getChauffage());
        map.put("exposition", l.getExposition() != null
                ? Arrays.asList(l.getExposition().split(",")) : null);
        map.put("adresse", Arrays.asList(numVoie, voie, codePostal, ville));
        map.put("piscine", Arrays.asList(
                Boolean.TRUE.equals(l.getPiscine()),
                Boolean.TRUE.equals(l.getPiscineCouverte()),
                l.getPiscineType(),
                l.getPiscineNettoyage()));
        map.put("garage", Arrays.asList(
                Boolean.TRUE.equals(l.getGarage()),
                l.getGarageHauteur()));
        return map;
    }
}