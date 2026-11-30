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
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ActiviteController {

    @Autowired
    ActiviteRepository activiteRepo;

    @Autowired
    AdresseRepository adresseRepo;

    @Autowired
    SecteurRepository secteurRepo;

    @Autowired
    SportRepository sportRepo;

    @Autowired
    ParcRepository parcRepo;

    @Autowired
    MagasinRepository magasinRepo;

    @Autowired
    EvenementRepository evenementRepo;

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
             m.addAttribute("pageRetour", activiteRepo.countByIdLessThan(id) / 20 + 1);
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
            @ModelAttribute Activite activite,
            // Catégorie choisie : sport, parc, magasin ou evenement
            @RequestParam String categorie,
            // Magasin
            @RequestParam(required = false) String typeMagasin,
            // Événement
            @RequestParam(required = false) String typeEvenement,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateDebut,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFin,
            @RequestParam(required = false) Integer prix,
            // Parc : une case non cochée n'envoie rien, d'où le false par défaut
            @RequestParam(defaultValue = "false") boolean parcEnfant,
            @RequestParam(defaultValue = "false") boolean dispositifSportif,
            @RequestParam(defaultValue = "false") boolean animauxAutorises,
            @RequestParam(defaultValue = "false") boolean pointDEau,
            RedirectAttributes redirectAttributes,  Model model) {

        // ===== 1. Vérifications, avant d'enregistrer quoi que ce soit =====
        String erreur = null;
        if (categorie.equals("magasin") && estVide(typeMagasin)) {
            erreur = "Le type de magasin est obligatoire.";
        } else if (categorie.equals("evenement")) {
            if (estVide(typeEvenement) || dateDebut == null || dateFin == null || prix == null) {
                erreur = "Pour un événement, le type, les dates et le prix sont obligatoires.";
            } else if (dateFin.isBefore(dateDebut)) {
                erreur = "La date de fin doit être après la date de début.";
            } else if (prix < 0) {
                erreur = "Le prix ne peut pas être négatif.";
            }
        }

        String tel = videVersNull(activite.getTelephone());
        if (erreur == null && tel != null) {
            boolean dejaPris;
            if (activite.getId() == null) {
                dejaPris = activiteRepo.existsByTelephone(tel);
            } else {
                dejaPris = activiteRepo.existsByTelephoneAndIdNot(tel, activite.getId());
            }
            if (dejaPris) {
                erreur = "Ce numéro de téléphone est déjà utilisé par une autre activité.";
            }
        }

        if (erreur != null) {
            model.addAttribute("secteurs", secteurRepo.findAll());
            model.addAttribute("error", erreur);
            return "form_activite";
        }

        // ===== 2. L'activité =====
        // L'adresse n'est pas enregistrée automatiquement avec l'activité : on la
        // sauvegarde d'abord
        activite.setAdresse(adresseRepo.save(activite.getAdresse()));

        // Le formulaire n'envoie que l'id du secteur : on récupère le vrai secteur en
        // base
        activite.setSecteur(secteurRepo.findById(activite.getSecteur().getId()).orElseThrow());

        // Un champ vide arrive en "" et pas en null (problème avec telephone, qui est
        // UNIQUE)
        activite.setDescription(videVersNull(activite.getDescription()));
        activite.setTelephone(videVersNull(activite.getTelephone()));
        activite.setHoraires(videVersNull(activite.getHoraires()));

        activite = activiteRepo.save(activite);
        Integer activiteId = activite.getId();

        // ===== 3. Supprimer l'ancienne catégorie si elle a changé =====
        if (!categorie.equals("sport") && sportRepo.existsById(activiteId)) {
            sportRepo.deleteById(activiteId);
        }
        if (!categorie.equals("parc") && parcRepo.existsById(activiteId)) {
            parcRepo.deleteById(activiteId);
        }
        if (!categorie.equals("magasin") && magasinRepo.existsById(activiteId)) {
            magasinRepo.deleteById(activiteId);
        }
        if (!categorie.equals("evenement") && evenementRepo.existsById(activiteId)) {
            evenementRepo.deleteById(activiteId);
        }

        // ===== 4. Créer ou mettre à jour la catégorie choisie =====
        if (categorie.equals("sport")) {
            if (!sportRepo.existsById(activiteId)) {
                sportRepo.save(new Sport(activiteId));
            }
        } else if (categorie.equals("parc")) {
            Parc parc = parcRepo.findById(activiteId).orElse(new Parc());
            parc.setId(activiteId);
            parc.setParcEnfant(parcEnfant);
            parc.setDispositifSportif(dispositifSportif);
            parc.setAnimauxAutorises(animauxAutorises);
            parc.setPointDEau(pointDEau);
            parcRepo.save(parc);
        } else if (categorie.equals("magasin")) {
            Magasin magasin = magasinRepo.findById(activiteId).orElse(new Magasin());
            magasin.setId(activiteId);
            magasin.setType(typeMagasin);
            magasinRepo.save(magasin);
        } else if (categorie.equals("evenement")) {
            Evenement evenement = evenementRepo.findById(activiteId).orElse(new Evenement());
            evenement.setId(activiteId);
            evenement.setType(typeEvenement);
            evenement.setDateDebut(dateDebut);
            evenement.setDateFin(dateFin);
            evenement.setPrix(prix);
            evenementRepo.save(evenement);
        }

        return "redirect:/activites/" + activiteId;
    }

    private boolean estVide(String s) {
        return s == null || s.isBlank();
    }

    private String videVersNull(String s) {
        return (s == null || s.isBlank()) ? null : s;
    }

    @PostMapping("/admin/activites/{id}/supprimer")
    public String supprimerActivite(@PathVariable Integer id) {

        long nbAvant = activiteRepo.countByIdLessThan(id);
        int page = (int) (nbAvant / 20) + 1;

        if (activiteRepo.existsById(id)) {
            activiteRepo.deleteById(id);
        }
        return "redirect:/activites/page/" + page;
    }
}