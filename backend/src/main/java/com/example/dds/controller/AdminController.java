package com.example.dds.controller;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AdminController {

    @Autowired
    AdherentRepository adherentRepo;

    // Espace admin : liste des adhérents
    @GetMapping("/admin")
    public String espaceAdmin(Model model) {
        model.addAttribute("adherents", adherentRepo.findAll());
        return "admin";
    }

    // Changer le rôle d'un adhérent
    @PostMapping("/admin/adherents/{id}/role")
    public String changerRole(@PathVariable Integer id, @RequestParam String role, Authentication authentication,
            RedirectAttributes redirectAttributes) {

        // On n'accepte que ces deux valeurs
        if (!role.equals("USER") && !role.equals("ADMIN")) {
            return "redirect:/admin";
        }

        Optional<Adherent> opt = adherentRepo.findById(id);
        if (opt.isEmpty()) {
            return "redirect:/admin";
        }
        Adherent adherent = opt.get();

        // Empêche l'admin de se retirer ses propres droits
        if (adherent.getEmail().equals(authentication.getName())) {
            redirectAttributes.addFlashAttribute("error", "Vous ne pouvez pas modifier votre propre rôle.");
            return "redirect:/admin";
        }

        adherent.setRole(role);
        adherentRepo.save(adherent);
        redirectAttributes.addFlashAttribute("success", "Rôle mis à jour.");
        return "redirect:/admin";
    }

    @PostMapping("/admin/adherents/{id}/supprimer")
    public String supprimerAdherent(@PathVariable Integer id,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        Optional<Adherent> opt = adherentRepo.findById(id);
        if (opt.isEmpty()) {
            return "redirect:/admin";
        }
        Adherent adherent = opt.get();

        // Empêche l'admin de supprimer son propre compte
        if (adherent.getEmail().equals(authentication.getName())) {
            redirectAttributes.addFlashAttribute("error", "Vous ne pouvez pas supprimer votre propre compte.");
            return "redirect:/admin";
        }

        adherentRepo.delete(adherent);
        redirectAttributes.addFlashAttribute("success", "Adhérent supprimé.");
        return "redirect:/admin";
    }
}