package com.example.dds.service;

import java.time.LocalDate;
import lombok.Data;

@Data
public class LogementFiltre {

    // Barre principale
    private LocalDate dateDebut;
    private LocalDate dateFin;
    private Integer voyageurs;
    private Integer prixMin;
    private Integer prixMax;
    private String tri;


    // Couchages, surfaces & configuration
    private Integer nbLitSimpleMin;
    private Integer nbLitDoubleMin;
    private Integer surfaceHabitableMin;
    private Integer surfaceTotaleMin;
    private Integer nbEtagesMax;
    private Integer distanceRouteMax;
    private String exposition;

    // Confort thermique (ENUM)
    private String climatisation;
    private String chauffage;

    // Piscine
    private Boolean piscine;
    private Boolean piscineCouverte;
    private String piscineType;
    private String piscineNettoyage;

    // Garage
    private Boolean garage;
    private Integer garageHauteurMin;

    // Équipements & accessibilité
    private Boolean wifi;
    private Boolean television;
    private Boolean balcon;
    private Boolean salleDeBainEtWcSepares;
    private Boolean animauxAutorises;
    private Boolean amenagementPersonneAMobiliteReduite;

    public void normaliser() {
        this.tri = nettoyer(this.tri);
        this.exposition = nettoyer(this.exposition);
        this.climatisation = nettoyer(this.climatisation);
        this.chauffage = nettoyer(this.chauffage);
        this.piscineType = nettoyer(this.piscineType);
        this.piscineNettoyage = nettoyer(this.piscineNettoyage);
    }

    public boolean estActif() {
        return dateDebut != null || dateFin != null || voyageurs != null
                || prixMin != null || prixMax != null || tri != null
                || nbLitSimpleMin != null || nbLitDoubleMin != null
                || surfaceHabitableMin != null || surfaceTotaleMin != null
                || nbEtagesMax != null || distanceRouteMax != null || exposition != null
                || climatisation != null || chauffage != null
                || Boolean.TRUE.equals(piscine) || Boolean.TRUE.equals(piscineCouverte)
                || piscineType != null || piscineNettoyage != null
                || Boolean.TRUE.equals(garage) || garageHauteurMin != null
                || Boolean.TRUE.equals(wifi) || Boolean.TRUE.equals(television)
                || Boolean.TRUE.equals(balcon) || Boolean.TRUE.equals(salleDeBainEtWcSepares)
                || Boolean.TRUE.equals(animauxAutorises)
                || Boolean.TRUE.equals(amenagementPersonneAMobiliteReduite);
    }

    private String nettoyer(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}