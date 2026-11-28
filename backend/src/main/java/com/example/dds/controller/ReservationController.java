package com.example.dds.controller;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class ReservationController {

    @Autowired
    private LogementRepository logementRepository;

    @GetMapping("/reservation/{id}")
    public String afficherReservation(@PathVariable long id, Model model) {
        Optional<Logement> opt = logementRepository.findById(id);

        if (opt.isEmpty()) {
            return "redirect:/logement?error=Logement introuvable";
        }

        Logement logement = opt.get();
        model.addAttribute("logement", logement);
        return "reservation";
    }
}