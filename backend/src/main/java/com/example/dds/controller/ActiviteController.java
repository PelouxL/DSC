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

@Controller
public class ActiviteController {

    @Autowired
    ActiviteRepository activiteRepo;

    @GetMapping("/activites")
    public String listActivites(Model model) {
        return activitePage(model, 1);
    }

    @GetMapping("/activites/page/{pageNum}")
    public String activitePage(Model model, @PathVariable int pageNum) {
        if (pageNum < 1) {
            return "redirect:/activites";
        }
        int pageSize = 10;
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
}