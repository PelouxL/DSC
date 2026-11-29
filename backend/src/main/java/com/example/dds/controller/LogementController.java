package com.example.dds.controller;

import java.util.HashMap;
import java.util.Map;
import java.util.Arrays;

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
import java.util.Optional;

import org.springframework.data.domain.Page;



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

    @GetMapping("/logement/{id}")
    public String afficheCarte(@PathVariable long id, Model m) {
        Optional<Logement> opt = repo.findById(id);
        if (opt.isEmpty()) {
            // we have an old url to a deleted card
            return "redirect:/logement?error=Logement introuvable";
        } else {
            Logement l = opt.get();
            m.addAttribute("logement", l);
            return "detail_logement";
        }
    }

    @PostMapping("/formLogement")
    public String enregistrerLogement(
            @ModelAttribute Logement logement,
            @RequestParam(required = false) Integer numVoie,
            @RequestParam(required = false) String voie,
            @RequestParam(required = false) String codePostal,
            @RequestParam(required = false) String ville,
            Model model
    ) {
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

        Adherent proprietaire = new Adherent();
        proprietaire.setId(1);
        logement.setProprietaire(proprietaire);

        if (logement.getSecteurId() == null) {
            logement.setSecteurId(1);
        }

        repo.save(logement);

        return "redirect:/logement";
    }
}