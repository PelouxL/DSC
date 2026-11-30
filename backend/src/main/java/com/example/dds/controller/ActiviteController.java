package com.example.dds.controller;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class ActiviteController {

    @Autowired
    ActiviteRepository activiteRepo;

    @Autowired
    AdresseRepository adresseRepo;

    @Autowired
    SecteurRepository secteurRepo;

    @GetMapping("/activites")
    public String listActivites(Model model) {
        return activitePage(model, 1);
    }

    @GetMapping("/activites/page/{pageNum}")
    public String activitePage(Model model, @PathVariable int pageNum) {
        if (pageNum < 1) {
            return "redirect:/activites";
        }
        int pageSize = 20;
        Pageable pageable = PageRequest.of(pageNum - 1, pageSize, Sort.by("id"));
        Page<Activite> page = activiteRepo.findAll(pageable);

        if (pageNum > page.getTotalPages() && page.getTotalPages() > 0) {
            return "redirect:/activites/page/" + page.getTotalPages();
        }

        List<Activite> contenu = page.getContent();

        model.addAttribute("currentPage", pageNum);
        model.addAttribute("totalPages", page.getTotalPages());
        model.addAttribute("sports", contenu.stream().filter(a -> a.getSport() != null).toList());
        model.addAttribute("parcs", contenu.stream().filter(a -> a.getParc() != null).toList());
        model.addAttribute("magasins", contenu.stream().filter(a -> a.getMagasin() != null).toList());
        model.addAttribute("evenements", contenu.stream().filter(a -> a.getEvenement() != null).toList());
        return "activites";
    }

    @GetMapping("/activites/{id}")
    public String afficheActivite(@PathVariable Integer id, Model m) {
        Optional<Activite> opt = activiteRepo.findById(id);
        if (opt.isEmpty()) {
            return "redirect:/activites?error=Activite introuvable";
        } else {
            Activite activite = opt.get();
            m.addAttribute("activite", activite);
            m.addAttribute("sport", activite.getSport());
            m.addAttribute("parc", activite.getParc());
            m.addAttribute("magasin", activite.getMagasin());
            m.addAttribute("evenement", activite.getEvenement());
            return "detail_activite";
        }
    }

    @GetMapping("/admin/activites/ajouter")
    public String formNouvelleActivite(Model model) {
        model.addAttribute("activite", new Activite());
        model.addAttribute("secteurs", secteurRepo.findAll());
        return "form_activite";
    }

    @GetMapping("/admin/activites/{id}/modifier")
    public String formModifierActivite(@PathVariable Integer id, Model model) {
        Optional<Activite> opt = activiteRepo.findById(id);
        if (opt.isEmpty()) {
            return "redirect:/activites";
        }
        model.addAttribute("activite", opt.get());
        model.addAttribute("secteurs", secteurRepo.findAll());
        return "form_activite";
    }

    @PostMapping("/admin/activites/enregistrer")
    public String enregistrerActivite(
            @RequestParam(required = false) Integer id,
            @RequestParam String nom,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String telephone,
            @RequestParam(required = false) String horaires,
            @RequestParam Integer secteurId,
            @RequestParam Integer numero,
            @RequestParam String voie,
            @RequestParam String codePostal,
            @RequestParam String ville) {

        Activite activite;

        if (id != null) {
            Optional<Activite> opt = activiteRepo.findById(id);
            if (opt.isPresent()) {
                activite = opt.get();
            } else {
                activite = new Activite();
            }
        } else {
            activite = new Activite();
        }

        // Adresse (obligatoire en base)
        Adresse adresse = activite.getAdresse() != null ? activite.getAdresse() : new Adresse();
        adresse.setNumero(numero);
        adresse.setVoie(voie);
        adresse.setCodePostal(codePostal);
        adresse.setVille(ville);
        adresseRepo.save(adresse);

        activite.setAdresse(adresse);
        activite.setSecteur(secteurRepo.findById(secteurId).orElseThrow());
        activite.setNom(nom);
        activite.setDescription(videVersNull(description));
        activite.setTelephone(videVersNull(telephone)); // UNIQUE en base : "" en double planterait
        activite.setHoraires(videVersNull(horaires));

        activiteRepo.save(activite);
        return "redirect:/activites/" + activite.getId();
    }

    private String videVersNull(String s) {
        return (s == null || s.isBlank()) ? null : s;
    }
}