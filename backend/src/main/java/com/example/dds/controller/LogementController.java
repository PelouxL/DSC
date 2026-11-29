package com.example.dds.controller;

import java.util.HashMap;
import java.util.Map;
import java.util.Arrays;
import java.util.Optional;

import java.time.LocalDate;

import com.example.dds.service.LlmService;
import com.example.dds.service.LogementService;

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

    // Affiche la page avec le formulaire (déplacé depuis HomeController)
    @GetMapping("/creeLogement")
    public String creeLogement() {
        return "creeLogement";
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
    public String logement(@RequestParam(defaultValue = "1") int page,
                            @RequestParam(required = false) LocalDate dateDebut,
                            @RequestParam(required = false) LocalDate dateFin,
                            @RequestParam(required = false) Integer voyageurs,
                            @RequestParam(required = false) Integer prixMin,
                            @RequestParam(required = false) Integer prixMax,
                            @RequestParam(required = false) String tri,
                            Model model) {

        if (page < 1) {
            return "redirect:/logement";
        }

        boolean enRecherche = (dateDebut != null || dateFin != null || voyageurs != null
            || prixMin != null || prixMax != null || (tri != null && !tri.isBlank()));

    Page<Logement> resultats = enRecherche
            ? logementService.rechercherLogements(dateDebut, dateFin, voyageurs, prixMin, prixMax, tri, page)
            : logementService.getLogements(page);

        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", resultats.getTotalPages());
        model.addAttribute("logements", resultats.getContent());
        model.addAttribute("enRecherche", enRecherche);

        // Critères conservés pour le formulaire et la pagination
        model.addAttribute("dateDebut", dateDebut);
        model.addAttribute("dateFin", dateFin);
        model.addAttribute("voyageurs", voyageurs);
        model.addAttribute("prixMin", prixMin);
        model.addAttribute("prixMax", prixMax);
        model.addAttribute("tri", tri);

        return "logement";
    }
    

/* 
    @GetMapping("/logement")
    public String logement(Model model) {
        return logementPage(model, 1);
    }

    @GetMapping("/logement/page/{pageNum}")
    public String logementPage(Model model, @PathVariable int pageNum) {
        if (pageNum < 1) {
            return "redirect:/logement"; // évite le plantage sur /logement/page/0
        }

        Page<Logement> page = logementService.getLogements(pageNum);

        model.addAttribute("currentPage", pageNum);
        model.addAttribute("totalPages", page.getTotalPages());
        model.addAttribute("logements", page.getContent());
        return "logement";
    }
*/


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

    @PostMapping("/logement/{id}/modifier")
    public String enregistrerModification(
            @PathVariable long id,
            @ModelAttribute Logement formLogement,
            @RequestParam(required = false) Integer numVoie,
            @RequestParam(required = false) String voie,
            @RequestParam(required = false) String codePostal,
            @RequestParam(required = false) String ville,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        Optional<Logement> opt = repo.findById(id);
        if (opt.isEmpty()) {
            return "redirect:/logement";
        }

        Logement existant = opt.get();
        if (!estProprietaire(existant, authentication)) {
            return "redirect:/logement/" + id;
        }

        // Informations générales
        existant.setNom(nettoyerTexte(formLogement.getNom()));
        existant.setType(nettoyerTexte(formLogement.getType()));
        existant.setDescription(nettoyerTexte(formLogement.getDescription()));
        existant.setMontantParNuit(formLogement.getMontantParNuit());

        // Capacité et surfaces
        existant.setNbLitSimple(formLogement.getNbLitSimple());
        existant.setNbLitDouble(formLogement.getNbLitDouble());
        existant.setNbEtages(formLogement.getNbEtages());
        existant.setSurfaceHabitable(formLogement.getSurfaceHabitable());
        existant.setSurfaceTotale(formLogement.getSurfaceTotale());

        // Piscine (null si absente pour respecter les ENUM SQL)
        boolean aPiscine = Boolean.TRUE.equals(formLogement.getPiscine());
        existant.setPiscine(aPiscine);
        existant.setPiscineCouverte(aPiscine ? Boolean.TRUE.equals(formLogement.getPiscineCouverte()) : null);
        existant.setPiscineType(aPiscine ? nettoyerTexte(formLogement.getPiscineType()) : null);
        existant.setPiscineNettoyage(aPiscine ? nettoyerTexte(formLogement.getPiscineNettoyage()) : null);

        // Équipements et confort (chaînes vides converties en null pour les ENUM SQL)
        existant.setClimatisation(nettoyerTexte(formLogement.getClimatisation()));
        existant.setChauffage(nettoyerTexte(formLogement.getChauffage()));
        existant.setSalleDeBainEtWcSepares(Boolean.TRUE.equals(formLogement.getSalleDeBainEtWcSepares()));
        existant.setTelevision(Boolean.TRUE.equals(formLogement.getTelevision()));
        existant.setWifi(Boolean.TRUE.equals(formLogement.getWifi()));

        // Garage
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

        // Mise à jour de l'adresse
        if (voie != null && !voie.isBlank() && codePostal != null && !codePostal.isBlank() && ville != null && !ville.isBlank()) {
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
        }

        repo.save(existant);
        redirectAttributes.addFlashAttribute("success", "Les informations du logement ont été mises à jour.");
        return "redirect:/logement/" + id;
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
            repo.delete(logement);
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
            Authentication authentication,
            Model model
    ) { 
        // Vérification de l'existence et récuperation des infos du propriétaire
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return "redirect:/formConnexion";
        }

        Optional<Adherent> adherentOpt = adherentRepo.findByEmail(authentication.getName());
        if (adherentOpt.isEmpty()) {
            return "redirect:/formConnexion";
        }

        // Verification de l'adresse et recupération
        Integer numeroFinal = numVoie != null ? numVoie : 0;
        String voieFinale = voie != null ? voie.trim() : "";
        String cpFinal = codePostal != null ? codePostal.trim() : "";
        String villeFinale = ville != null ? ville.trim() : "";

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
        
        // Verification de doublon pour le logement si doublon renvoi sur le form
        if (adresse.getId() != null && repo.existsByAdresse(adresse)) {
            Map<String, Object> donneesFormulaire = new HashMap<>();
            donneesFormulaire.put("nom", logement.getNom());
            donneesFormulaire.put("montant_par_nuit", logement.getMontantParNuit());
            donneesFormulaire.put("type", logement.getType());
            donneesFormulaire.put("nb_etages", logement.getNbEtages());
            donneesFormulaire.put("surface_habitable", logement.getSurfaceHabitable());
            donneesFormulaire.put("surface_totale", logement.getSurfaceTotale());
            donneesFormulaire.put("distance_route", logement.getDistanceRoute());
            donneesFormulaire.put("nb_lits_simples", logement.getNbLitSimple());
            donneesFormulaire.put("nb_lits_doubles", logement.getNbLitDouble());
            donneesFormulaire.put("adresse", Arrays.asList(
                    numVoie,
                    voieFinale,
                    cpFinal,
                    villeFinale
            ));

            model.addAttribute("logement", donneesFormulaire);
            model.addAttribute("erreur", "Un logement est déjà enregistré à cette adresse.");
            return "formLogement";
        }

        logement.setAdresse(adresse);
        logement.setProprietaire(adherentOpt.get());

        if (logement.getSecteurId() == null) {
            logement.setSecteurId(1);
        }

        repo.save(logement);

        return "redirect:/logement";
    }
}