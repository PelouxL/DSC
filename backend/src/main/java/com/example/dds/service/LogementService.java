package com.example.dds.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.example.dds.controller.Logement;
import com.example.dds.controller.LogementRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

@Service
public class LogementService {

    @Autowired
    LogementRepository logementRepo;

    private static final int TAILLE_PAGE = 9;

    public List<Logement> getLogements() {
        return logementRepo.findAll();
    }

    public Page<Logement> getLogements(int pageNum) {
        Pageable pagination = PageRequest.of(pageNum - 1, TAILLE_PAGE, Sort.by("id"));
        return logementRepo.findAll(pagination);
    }

    public Page<Logement> rechercherParCapacite(LocalDate dateDebut, LocalDate dateFin, int voyageurs, int pageNum) {
    Pageable pageable = PageRequest.of(pageNum - 1, 9); // adapte '9' si tu utilises une autre taille de page
    return logementRepo.rechercherParCapacite(voyageurs, pageable);
    }

    public Page<Logement> rechercherLogements(
            LocalDate dateDebut,
            LocalDate dateFin,
            Integer voyageurs,
            Integer prixMin,
            Integer prixMax,
            String tri,
            int pageNum) {

        Sort sort = Sort.unsorted();
        if ("prix_asc".equals(tri)) {
            sort = Sort.by("montantParNuit").ascending();
        } else if ("prix_desc".equals(tri)) {
            sort = Sort.by("montantParNuit").descending();
        }

        Pageable pageable = PageRequest.of(pageNum - 1, TAILLE_PAGE, sort);
        return logementRepo.rechercherLogements(voyageurs, prixMin, prixMax, pageable);
    }

}