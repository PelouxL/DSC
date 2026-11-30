package com.example.dds.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.example.dds.controller.Logement;
import com.example.dds.controller.LogementRepository;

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

    public Page<Logement> rechercherLogements(LogementFiltre f, int pageNum) {
        Sort sort = Sort.unsorted();
        if ("prix_asc".equals(f.getTri())) {
            sort = Sort.by("montantParNuit").ascending();
        } else if ("prix_desc".equals(f.getTri())) {
            sort = Sort.by("montantParNuit").descending();
        } else if ("surface_desc".equals(f.getTri())) {
            sort = Sort.by("surfaceHabitable").descending();
        }

        Pageable pageable = PageRequest.of(pageNum - 1, TAILLE_PAGE, sort);

        return logementRepo.rechercherLogements(
                f.getDateDebut(),
                f.getDateFin(),
                f.getVoyageurs(),
                f.getPrixMin(),
                f.getPrixMax(),
                f.getNbLitSimpleMin(),
                f.getNbLitDoubleMin(),
                f.getSurfaceHabitableMin(),
                f.getSurfaceTotaleMin(),
                f.getNbEtagesMax(),
                f.getDistanceRouteMax(),
                f.getExposition(),
                f.getClimatisation(),
                f.getChauffage(),
                Boolean.TRUE.equals(f.getPiscine()) ? Boolean.TRUE : null,
                Boolean.TRUE.equals(f.getPiscineCouverte()) ? Boolean.TRUE : null,
                f.getPiscineType(),
                f.getPiscineNettoyage(),
                Boolean.TRUE.equals(f.getGarage()) ? Boolean.TRUE : null,
                f.getGarageHauteurMin(),
                Boolean.TRUE.equals(f.getWifi()) ? Boolean.TRUE : null,
                Boolean.TRUE.equals(f.getTelevision()) ? Boolean.TRUE : null,
                Boolean.TRUE.equals(f.getBalcon()) ? Boolean.TRUE : null,
                Boolean.TRUE.equals(f.getSalleDeBainEtWcSepares()) ? Boolean.TRUE : null,
                Boolean.TRUE.equals(f.getAnimauxAutorises()) ? Boolean.TRUE : null,
                Boolean.TRUE.equals(f.getAmenagementPersonneAMobiliteReduite()) ? Boolean.TRUE : null,
                pageable);
    }
}